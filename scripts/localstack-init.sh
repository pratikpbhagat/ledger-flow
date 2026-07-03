#!/usr/bin/env bash
# Provisions the SNS topics and SQS queues (+ DLQs) LedgerFlow needs against LocalStack.
# Runs automatically on LocalStack startup via the /etc/localstack/init/ready.d hook, and can
# also be re-run manually (e.g. `AWS_ENDPOINT_URL=http://localhost:4566 ./scripts/localstack-init.sh`)
# after `docker compose up` if you need to reprovision without restarting the container.
set -euo pipefail

REGION="us-east-1"
MAX_RECEIVE_COUNT=5
ENDPOINT="${AWS_ENDPOINT_URL:-http://localhost:4566}"

AWS_CMD=(aws --endpoint-url "$ENDPOINT" --region "$REGION")
if command -v awslocal >/dev/null 2>&1; then
  AWS_CMD=(awslocal --region "$REGION")
fi

create_topic() {
  local name=$1
  local extra_attrs=${2:-}
  if [[ -n "$extra_attrs" ]]; then
    "${AWS_CMD[@]}" sns create-topic --name "$name" --attributes "$extra_attrs" >/dev/null
  else
    "${AWS_CMD[@]}" sns create-topic --name "$name" >/dev/null
  fi
  echo "topic ready: $name"
}

topic_arn() {
  "${AWS_CMD[@]}" sns list-topics --query "Topics[?ends_with(TopicArn, ':$1')].TopicArn" --output text
}

# Creates $1 (queue) with a DLQ named $2, wires a redrive policy (max receive count before DLQ),
# and echoes the main queue's URL.
create_queue_with_dlq() {
  local queue_name=$1
  local dlq_name=$2
  local fifo=$3 # "true" or "false"

  local dlq_attrs="{}"
  if [[ "$fifo" == "true" ]]; then
    dlq_attrs='{"FifoQueue":"true"}'
  fi
  local dlq_url
  dlq_url=$("${AWS_CMD[@]}" sqs create-queue --queue-name "$dlq_name" --attributes "$dlq_attrs" --query QueueUrl --output text)
  local dlq_arn
  dlq_arn=$("${AWS_CMD[@]}" sqs get-queue-attributes --queue-url "$dlq_url" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

  # Escaped so it survives being embedded as a *string value* inside queue_attrs below -
  # RedrivePolicy's value is itself JSON, so its quotes must be backslash-escaped.
  local redrive_policy
  redrive_policy=$(printf '{\\\"deadLetterTargetArn\\\":\\\"%s\\\",\\\"maxReceiveCount\\\":\\\"%s\\\"}' "$dlq_arn" "$MAX_RECEIVE_COUNT")

  local queue_attrs
  if [[ "$fifo" == "true" ]]; then
    queue_attrs=$(printf '{"FifoQueue":"true","RedrivePolicy":"%s"}' "$redrive_policy")
  else
    queue_attrs=$(printf '{"RedrivePolicy":"%s"}' "$redrive_policy")
  fi

  "${AWS_CMD[@]}" sqs create-queue --queue-name "$queue_name" --attributes "$queue_attrs" >/dev/null
  echo "queue ready: $queue_name (dlq: $dlq_name, maxReceiveCount=$MAX_RECEIVE_COUNT)"
}

subscribe() {
  local topic_name=$1
  local queue_name=$2

  local topic_arn_value
  topic_arn_value=$(topic_arn "$topic_name")
  local queue_url
  queue_url=$("${AWS_CMD[@]}" sqs get-queue-url --queue-name "$queue_name" --query QueueUrl --output text)
  local queue_arn
  queue_arn=$("${AWS_CMD[@]}" sqs get-queue-attributes --queue-url "$queue_url" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

  "${AWS_CMD[@]}" sns subscribe \
    --topic-arn "$topic_arn_value" \
    --protocol sqs \
    --notification-endpoint "$queue_arn" \
    --attributes '{"RawMessageDelivery":"true"}' >/dev/null
  echo "subscribed: $topic_name -> $queue_name"
}

# Topics
create_topic "transactions-raw"
create_topic "transactions-valid"
create_topic "transactions-rejected"
create_topic "transactions-reconciled"
create_topic "transactions-enriched.fifo" "FifoTopic=true,ContentBasedDeduplication=false"

# Queues + DLQs
create_queue_with_dlq "validation-sub" "validation-sub-dlq" "false"
create_queue_with_dlq "enrichment-sub" "enrichment-sub-dlq" "false"
create_queue_with_dlq "rejected-sub" "rejected-sub-dlq" "false"
create_queue_with_dlq "reconciliation-sub.fifo" "reconciliation-sub-dlq.fifo" "true"

# Subscriptions (fan-out: topic -> per-consumer queue)
subscribe "transactions-raw" "validation-sub"
subscribe "transactions-valid" "enrichment-sub"
subscribe "transactions-rejected" "rejected-sub"
subscribe "transactions-enriched.fifo" "reconciliation-sub.fifo"

echo "LedgerFlow AWS resources provisioned."
