#Base Image centos default version:latest
ARG BASE_IMG=art-hq.intranet.qualys.com:5006/secure/oraclelinux7/zing/java-no-root
ARG BASE_IMG_VERSION=21.08.300.0-4-jdk8.0.321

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
ARG HOME_DIR=/home/app/java
ARG DATA_DIR=/tmp/itam/itam_ps_api_data
ARG TARGET_JAR_NAME=app.jar
ARG LIB_DIR=/tmp/lib/
ARG SPRING_ACTIVE_PROFILE=override
#----------------------------------


#Image build time initialization
#----------------------------------
RUN mkdir -p ${HOME_DIR} &&\
	mkdir -p ${DATA_DIR} &&\
    mkdir -p ${LOG_DIR} &&\
	mkdir -p ${LIB_DIR}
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
ENV HOME_DIR=${HOME_DIR}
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


#Adding required libraries and jars
#----------------------------------
ADD ${SERVICE_JAR} ${HOME_DIR}/${TARGET_JAR_NAME}/
ADD ${STARTUP_SCRIPT} ${HOME_DIR}
#ADD ${CONFIG_FILE} ${CONFIG_DIR}
#----------------------------------

#Setting working directory to root
WORKDIR ${HOME_DIR}

#make app as owner of /tmp and give rwx permission.
USER root
RUN chown -R app:app ${HOME_DIR}
RUN chmod -R 755 ${HOME_DIR}
USER app

#Startup script
ENTRYPOINT ["sh", "-c","${HOME_DIR}/run_itam_ps_api_service.sh"]
