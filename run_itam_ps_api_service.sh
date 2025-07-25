#!/busybox/sh


: ${SPRING_ACTIVE_PROFILE:="override"}
: ${VAULT_TOKEN_FILE:=""}
: ${CONSUL_REFRESH_WATCH_ENABLED:=false}

JAVAOPTS="-Djava.security.egd=file:/dev/./urandom \
    -XX:MaxRAMPercentage=$XMX_VALUE \
    -XX:MaxMetaspaceSize=$MAX_METASPACE_SIZE \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=$HEAP_DUMP_PATH \
    -XX:GPGCNewGenPoolMXBeanName=GenPauselessNewGen-eden \
    -Dspring.profiles.active=$SPRING_ACTIVE_PROFILE \
    -Dspring.application.version=$APP_VERSION \
	-Dspring.cloud.consul.host=$CONSUL_HOST \
	-Dspring.cloud.consul.port=$CONSUL_PORT \
	-Dspring.cloud.consul.config.prefix=$CONSUL_PREFIX \
    -Dspring.cloud.vault.host=$VAULT_HOST \
    -Dspring.cloud.vault.port=$VAULT_PORT \
    -Dspring.cloud.vault.scheme=$VAULT_SCHEME \
    -Dspring.cloud.vault.authentication=$VAULT_AUTHENTICATION \
    -Dspring.cloud.vault.token=$(head -1 $VAULT_TOKEN_FILE) \
    -Dspring.cloud.vault.application-name=$VAULT_APP_NAME \
    -Dspring.cloud.vault.dynamic-secret-path=$DYNAMIC_VAULT_APP_NAME \
    -Dspring.cloud.vault.dynamic-secret-enabled=$DYNAMIC_SECRET_ENABLED \
    -Dspring.cloud.vault.app-role.role-id=$ROLEID_FILE \
    -Dspring.cloud.vault.app-role.secret-id=$SECRETID_FILE \
    -Dswagger.host=$K8S_LB_HOST \
	  -Dswagger.basepath=$K8S_INGRESS_PATH \
    -Dlogging.destination=$LOGSTASH_SERVER \
	-Dlogging.ringbuffersize=$RING_BUFFER \
	-Dlogging.file=$FILE_NAME \
	-Dlogging.path=$FILE_PATH \
	-Dspring.cloud.consul.config.watch.enabled=$CONSUL_REFRESH_WATCH_ENABLED \
	-Djavax.net.ssl.trustStore=$TRUST_STORE \
	-Ddomain_name=$(echo "$CONSUL_HOST" | cut -d "." -f2-20) "
ENABLE_JMX_CMD="-Dcom.sun.management.jmxremote.rmi.port=$JMX_PORT \
                -Dcom.sun.management.jmxremote=true \
                -Dcom.sun.management.jmxremote.port=$JMX_PORT \
                -Dcom.sun.management.jmxremote.ssl=false \
                -Dcom.sun.management.jmxremote.authenticate=false \
                -Dcom.sun.management.jmxremote.local.only=false \
                -Djava.rmi.server.hostname=$HOST_IP "
SERVICE_RUN_CMD="java $JAVAOPTS"
JAR_CMD="-jar $HOME/$TARGET_JAR_NAME"
if $ENABLE_JMX; then
  SERVICE_RUN_CMD="$SERVICE_RUN_CMD $ENABLE_JMX_CMD"
fi

if $APPD_ENABLED; then
  ENABLE_APPD_CMD=" -javaagent:$APPD_JAVA_AGENT \
      -Dappdynamics.http.proxyHost=$APPD_JAVA_AGENT_PROXY_HOST \
      -Dappdynamics.http.proxyPort=$APPD_JAVA_AGENT_PROXY_PORT \
      -Dappdynamics.agent.nodeName=$APPD_NODE_NAME \
      -Dappdynamics.agent.accountAccessKey=$APPD_ACCESS_KEY \
      -Dappdynamics.agent.applicationName=$APPD_APPLICATION_NAME \
      -Dappdynamics.jvm.shutdown.mark.node.as.historical=true \
      -Dappdynamics.agent.tierName=$APPD_TIER_NAME "
fi

if $APPD_ENABLED; then
  SERVICE_RUN_CMD="$SERVICE_RUN_CMD $ENABLE_APPD_CMD"
fi

SERVICE_RUN_CMD="$SERVICE_RUN_CMD $JAR_CMD"

echo "Running command : [$SERVICE_RUN_CMD]"

#Starting service
exec $SERVICE_RUN_CMD 2>&1
