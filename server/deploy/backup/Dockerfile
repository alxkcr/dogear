FROM postgres:18.7-alpine

RUN apk add --no-cache curl jq rclone

COPY backup.sh /usr/local/bin/backup
COPY schedule.sh /usr/local/bin/schedule
RUN chmod 0755 /usr/local/bin/backup /usr/local/bin/schedule

USER postgres
ENTRYPOINT []
CMD ["schedule"]
