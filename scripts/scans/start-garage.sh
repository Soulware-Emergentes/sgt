#!/usr/bin/env bash
# Starts the local object store for field sheets' scans: a single-node Garage in Docker, its S3 API
# on localhost:3900. The first run also lays out the node, creates the bucket, imports the dev key
# .env.example names, and lets the web app upload and read scans from the browser. Later runs only
# start the container again. Data survives in the sgt-garage-meta and sgt-garage-data volumes.
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NAME=sgt-garage
IMAGE=docker.io/dxflrs/garage:v2.6.0
BUCKET=field-sheets
KEY_ID=GK54cdaa1ab89a26d0f877e62c
KEY_SECRET=16ac6b7c18b5ce74f17f7ed749b5c07cacbced68d01f1ea5b2cda9854f876e50
ORIGIN=http://localhost:4200

garage() { docker exec "$NAME" /garage "$@"; }

if docker container inspect "$NAME" >/dev/null 2>&1; then
  docker start "$NAME" >/dev/null
  echo "[garage] started on http://localhost:3900"
  exit 0
fi

docker run -d --name "$NAME" \
  -p 3900:3900 \
  -v "$DIR/garage.toml:/etc/garage.toml:ro,z" \
  -v sgt-garage-meta:/var/lib/garage/meta \
  -v sgt-garage-data:/var/lib/garage/data \
  "$IMAGE" >/dev/null

until garage status >/dev/null 2>&1; do sleep 1; done

NODE=$(garage node id -q | cut -d@ -f1)
garage layout assign -z dev -c 1G "$NODE" >/dev/null
garage layout apply --version 1 >/dev/null
garage bucket create "$BUCKET" >/dev/null
garage key import --yes -n sgt "$KEY_ID" "$KEY_SECRET" >/dev/null
garage bucket allow --read --write --owner "$BUCKET" --key sgt >/dev/null

# The browser PUTs the scan to a presigned URL and opens it the same way, so the bucket has to
# allow the web app's origin.
docker run --rm --network host \
  -e AWS_ACCESS_KEY_ID="$KEY_ID" -e AWS_SECRET_ACCESS_KEY="$KEY_SECRET" -e AWS_DEFAULT_REGION=garage \
  docker.io/amazon/aws-cli s3api put-bucket-cors \
  --endpoint-url http://localhost:3900 --bucket "$BUCKET" \
  --cors-configuration "{\"CORSRules\":[{\"AllowedOrigins\":[\"$ORIGIN\"],\"AllowedMethods\":[\"GET\",\"PUT\"],\"AllowedHeaders\":[\"*\"],\"ExposeHeaders\":[\"ETag\"],\"MaxAgeSeconds\":3600}]}"

echo "[garage] set up and started on http://localhost:3900, bucket $BUCKET"
