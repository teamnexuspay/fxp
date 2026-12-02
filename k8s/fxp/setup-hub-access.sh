#!/usr/bin/env bash
# Sets up fxp's access to the NexusPay hub in the cluster, and prints what goes into the hub's config.
#
#   1. Client certificate: uses ./certs/client.crt + client.key if present; otherwise makes a dev CA and a client
#      certificate for FXPMSP (certs/participants-ca.*). The hub's CA certificate (to trust the hub) is
#      ./certs/nexuspay-ca.crt; without it the dev CA is used (fine only if the hub's server cert is signed by it).
#      Creates or updates the Kubernetes secret fxp-nexuspay-certs (namespace fxp) from the three files.
#   2. Callback secret: generates one (or uses FXP_CALLBACK_SECRET) and stores it in AWS Secrets Manager as
#      fxp/nexuspay -> callback-secret, which k8s/fxp/externalsecret.yaml copies into fxp-secrets.
#   3. Prints the hub's FXPMSP entry (clientCertSha256, endpoint, callbackKeyId) and the env value it needs.
#
# Needs: openssl, kubectl (pointing at the cluster), aws (for step 2; skipped with --skip-aws).
# Then set NEXUS_SSL_BUNDLE=nexuspay and NEXUS_URL in k8s/fxp/deployment.yaml and restart fxp.

set -Eeuo pipefail
cd "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

NAMESPACE=fxp
SECRET=fxp-nexuspay-certs
AWS_SECRET_ID=fxp/nexuspay
AWS_REGION="${AWS_REGION:-ap-southeast-2}"
KEY_ID="${FXP_CALLBACK_KEY_ID:-nexus-fxp-2026-11}"
SKIP_AWS=false
[ "${1:-}" = "--skip-aws" ] && SKIP_AWS=true

mkdir -p certs
cd certs

# 1. Certificates
if [ ! -f client.crt ] || [ ! -f client.key ]; then
  echo "No certs/client.crt + client.key: making a dev CA and an FXPMSP client certificate"
  if [ ! -f participants-ca.key ]; then
    openssl req -x509 -newkey rsa:3072 -nodes -days 825 -subj "/CN=NexusPay dev participants CA" \
      -keyout participants-ca.key -out participants-ca.crt 2>/dev/null
  fi
  openssl req -newkey rsa:3072 -nodes -subj "/O=FXPMSP/CN=fxp" -keyout client.key -out client.csr 2>/dev/null
  printf 'extendedKeyUsage=clientAuth\nkeyUsage=digitalSignature,keyEncipherment\n' > client.ext
  openssl x509 -req -in client.csr -CA participants-ca.crt -CAkey participants-ca.key -CAcreateserial \
    -days 825 -extfile client.ext -out client.crt 2>/dev/null
  rm -f client.csr client.ext
  echo "  The hub must trust certs/participants-ca.crt (its tls.clientCa)."
fi
if [ ! -f nexuspay-ca.crt ]; then
  if [ -f participants-ca.crt ]; then
    echo "No certs/nexuspay-ca.crt: using the dev CA to trust the hub (put the hub's server CA here if it differs)"
    cp participants-ca.crt nexuspay-ca.crt
  else
    echo "Put the CA that signed the hub's server certificate at k8s/fxp/certs/nexuspay-ca.crt" >&2
    exit 1
  fi
fi
openssl x509 -in client.crt -noout >/dev/null
kubectl get namespace "$NAMESPACE" >/dev/null 2>&1 || kubectl create namespace "$NAMESPACE"
kubectl -n "$NAMESPACE" create secret generic "$SECRET" \
  --from-file=client.crt --from-file=client.key --from-file=nexuspay-ca.crt \
  --dry-run=client -o yaml | kubectl apply -f -
FINGERPRINT=$(openssl x509 -in client.crt -outform DER | openssl dgst -sha256 -hex | awk '{print tolower($NF)}')

# 2. Callback secret
CALLBACK_SECRET="${FXP_CALLBACK_SECRET:-$(openssl rand -hex 32)}"
if [ "$SKIP_AWS" = false ]; then
  VALUE=$(printf '{"callback-secret":"%s"}' "$CALLBACK_SECRET")
  if aws secretsmanager describe-secret --region "$AWS_REGION" --secret-id "$AWS_SECRET_ID" >/dev/null 2>&1; then
    aws secretsmanager put-secret-value --region "$AWS_REGION" --secret-id "$AWS_SECRET_ID" --secret-string "$VALUE" >/dev/null
  else
    aws secretsmanager create-secret --region "$AWS_REGION" --name "$AWS_SECRET_ID" --secret-string "$VALUE" >/dev/null
  fi
  echo "Stored the callback secret in AWS Secrets Manager ($AWS_SECRET_ID); the ExternalSecret copies it within 1h"
  echo "  (or now: kubectl -n $NAMESPACE annotate externalsecret fxp-secrets force-sync=\$(date +%s) --overwrite)"
fi

# 3. What the hub needs
PORT=$(kubectl -n "$NAMESPACE" get service fxp-backend -o jsonpath='{.spec.ports[0].port}' 2>/dev/null || echo 8080)
cat <<EOF

Add this to the hub's gateway config ("orgs"), replacing its FXPMSP entry:

    {
      "msp": "FXPMSP",
      "roles": ["fxp"],
      "clientCertSha256": ["$FINGERPRINT"],
      "certPath": "<the FXP's Fabric identity cert, as before>",
      "keyPath": "<the FXP's Fabric identity key, as before>",
      "endpoint": "http://fxp-backend.$NAMESPACE.svc.cluster.local:$PORT",
      "callbackKeyId": "$KEY_ID",
      "callbackSecretEnv": "FXP_CALLBACK_SECRET"
    }

and give the hub the environment variable (keep it secret):

    FXP_CALLBACK_SECRET=$CALLBACK_SECRET

The hub's tls.clientCa must include the CA that signed certs/client.crt.
EOF
