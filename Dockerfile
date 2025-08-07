#Non Root Distroless Base Image
ARG BASE_IMG=art-hq.intranet.qualys.com:5006/secure/distroless/debian12/zing/java-nonroot
ARG BASE_IMG_VERSION=24.08.300.0-2-jre17.0.13.0.101

FROM ${BASE_IMG}:${BASE_IMG_VERSION}


#Labels
#----------------------------------
LABEL service="com.qualys.itam.itam-ps-api-service"
LABEL description="This image encompasses the itam-ps-api-service. \
It is responsible for providing the APIs needed to access the ITAM Passive scan reconciled data."
#----------------------------------


#Build Time arguments
#----------------------------------
ARG SERVICE_JAR=./target/itam-ps-api-service-*.jar
ARG STARTUP_SCRIPT=run_itam_ps_api_service.sh
ARG CONFIG_FILE=0
ARG CONFIG_DIR=/tmp/config/
ARG LOG_DIR=/tmp/logs/
ARG DATA_DIR=/tmp/itam/itam_ps_api_data
ARG TARGET_JAR_NAME=app.jar
ARG LIB_DIR=/tmp/lib/
ARG SPRING_ACTIVE_PROFILE=override
#----------------------------------


#Environment variables
#----------------------------------
ENV ENABLE_DEBUG=0
ENV JMX_PORT=${JMX_PORT}
ENV HOST_IP=${HOST_IP}
ENV ENABLE_JMX=${ENABLE_JMX}
ENV SERVICE_JAR=${SERVICE_JAR}
ENV CONFIG_FILE=${CONFIG_FILE}
ENV CONFIG_DIR=${CONFIG_DIR}
ENV DATA_DIR=${DATA_DIR}
ENV LOG_DIR=${LOG_DIR}
ENV LIB_DIR=${LIB_DIR}
ENV TARGET_JAR_NAME=${TARGET_JAR_NAME}
ENV SPRING_ACTIVE_PROFILE=${SPRING_ACTIVE_PROFILE}
#----------------------------------


#Setting volumes
#----------------------------------
VOLUME ${LOG_DIR}
VOLUME ${DATA_DIR}
VOLUME ${CONFIG_DIR}
VOLUME ${LIB_DIR}
#----------------------------------

USER root
#Image build time initialization
RUN /busybox/mkdir -p ${HOME}
RUN /busybox/mkdir -p ${DATA_DIR}
RUN /busybox/mkdir -p ${LOG_DIR}
RUN /busybox/mkdir -p ${LIB_DIR}
WORKDIR ${HOME}

#Adding required libraries and jars
COPY ${SERVICE_JAR} ${HOME}/${TARGET_JAR_NAME}
COPY ${STARTUP_SCRIPT} ${HOME}

RUN /busybox/chown -R app:app ${HOME}
RUN /busybox/chmod -R 755 ${HOME}

USER app
#Startup script
ENTRYPOINT ["/busybox/sh", "/home/app/run_itam_ps_api_service.sh"]
