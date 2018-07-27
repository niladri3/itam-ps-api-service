#!/bin/bash


: ${CONSUL_HOST:=""}
: ${POD_HOST:="p09.eng.in03.qualys.com"}
: ${CONSUL_PORT:=80}
: ${CONSUL_PREFIX:=""}
: ${LOGSTASH_SERVER:=""}
: ${RING_BUFFER:="16384"}
: ${FILE_NAME:="application.json"}
: ${FILE_PATH:="/tmp"}
: ${XMX_VALUE:=""}
: ${MAX_METASPACE_SIZE:=""}
: ${HEAP_DUMP_PATH:="/tmp"}
: ${APP_VERSION:=""}
: ${SPRING_ACTIVE_PROFILE:="override"}

JAVAOPTS="-Djava.security.egd=file:/dev/./urandom \
    -Xmx$XMX_VALUE \
    -XX:MaxMetaspaceSize=$MAX_METASPACE_SIZE \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=$HEAP_DUMP_PATH \
    -Dspring.profiles.active=$SPRING_ACTIVE_PROFILE \
    -Dspring.application.version=$APP_VERSION \
	-Dspring.cloud.consul.host=$CONSUL_HOST \
	-Dspring.cloud.consul.port=$CONSUL_PORT \
	-Dspring.cloud.consul.config.prefix=$CONSUL_PREFIX \
    -Dlogging.destination=$LOGSTASH_SERVER \
	-Dlogging.ringbuffersize=$RING_BUFFER \
	-Dlogging.file=$FILE_NAME \
	-Dlogging.path=$FILE_PATH \
	-Ddomain_name=$(echo "$CONSUL_HOST" | cut -d "." -f2-20) "

SERVICE_RUN_CMD="/usr/bin/java $JAVAOPTS"
JAR_CMD="-jar $TARGET_DIR/$TARGET_JAR_NAME"

SERVICE_RUN_CMD="$SERVICE_RUN_CMD $JAR_CMD"

echo "Running command : [$SERVICE_RUN_CMD]"

#Starting service
exec $SERVICE_RUN_CMD 2>&1 | tee -a $LOG_DIR/stdout.log
