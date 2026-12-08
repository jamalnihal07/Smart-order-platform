#!/usr/bin/env bash

set -euo pipefail

NAMESPACE="smart-order"

SERVICE="${SERVICE:?SERVICE environment variable is required}"

ROLLBACK_TIMEOUT="${ROLLBACK_TIMEOUT:-300s}"

echo "=============================================="
echo "Kubernetes Rollback"
echo "Service   : ${SERVICE}"
echo "Namespace : ${NAMESPACE}"
echo "=============================================="

echo ""
echo "Current rollout history:"
kubectl -n "${NAMESPACE}" rollout history deployment/"${SERVICE}"

echo ""
echo "Starting rollback..."

kubectl -n "${NAMESPACE}" rollout undo deployment/"${SERVICE}"

echo ""
echo "Waiting for rollback to complete..."

kubectl -n "${NAMESPACE}" rollout status \
  deployment/"${SERVICE}" \
  --timeout="${ROLLBACK_TIMEOUT}"

echo ""
echo "Rollback completed successfully."

echo ""
echo "Current deployment image:"

kubectl -n "${NAMESPACE}" get deployment "${SERVICE}" \
  -o jsonpath="{.spec.template.spec.containers[0].image}"

echo ""
echo ""
echo "=============================================="
echo "Rollback verification completed."
echo "=============================================="