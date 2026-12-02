#!/usr/bin/env bash
# Safety net before uploading reports to GitHub.
# Searches the given folder for the real value of every secret.
# If any secret is found, the job fails and the report is NOT uploaded.
set -u

FOLDER="$1"
FOUND=0

for NAME in PAYMOB_API_KEY PAYMOB_SECRET_KEY PAYMOB_HMAC_SECRET SAVED_CARD_TOKEN; do
  VALUE="${!NAME:-}"
  if [ ${#VALUE} -lt 8 ]; then
    continue
  fi
  if grep -rqF -- "$VALUE" "$FOLDER" 2>/dev/null; then
    echo "::error::$NAME was found inside $FOLDER. The report will not be uploaded."
    FOUND=1
  fi
done

if [ "$FOUND" -eq 0 ]; then
  echo "No secrets found in $FOLDER"
fi
exit $FOUND
