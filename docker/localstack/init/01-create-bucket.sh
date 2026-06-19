#!/usr/bin/env bash
set -euo pipefail

BUCKET_NAME="${AWS_S3_BUCKET:-wallet-fallback}"

echo "[localstack-init] Creating S3 bucket: ${BUCKET_NAME}"
awslocal s3 mb "s3://${BUCKET_NAME}" 2>/dev/null || echo "[localstack-init] Bucket already exists"

awslocal s3 ls
echo "[localstack-init] LocalStack S3 ready"
