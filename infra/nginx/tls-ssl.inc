# 443 스위치 — 배포 스크립트가 Let's Encrypt 인증서(cert-name fillsa)가 있을 때만
# ~/app/nginx/tls.d/ssl.inc 로 복사한다. default.conf 의 모든 server 블록이 include 한다.
# (conf.d/*.conf 만 자동 로드되므로 .inc 는 include 될 때만 읽힌다)
listen 443 ssl;
http2 on;
ssl_certificate     /etc/letsencrypt/live/fillsa/fullchain.pem;
ssl_certificate_key /etc/letsencrypt/live/fillsa/privkey.pem;
ssl_protocols TLSv1.2 TLSv1.3;
ssl_session_cache shared:fillsa_ssl:10m;
ssl_session_timeout 1d;
