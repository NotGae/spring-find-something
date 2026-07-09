#!/bin/sh

envsubst '${VITE_KAKAO_DEFAULT_JS_KEY} ${VITE_API_BASE_URL}' \
  < /usr/share/nginx/html/env.js.template \
  > /usr/share/nginx/html/env.js

exec "$@"