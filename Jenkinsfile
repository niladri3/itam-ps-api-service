@Library("jenkins-libraries-v2@master")
import com.qualys.pipeline.*

def templateName = "generic-docker-template"
def branch = "master"
def nodeLabel = "oeljenkinsworker002"

pipeline = loadPipelineTemplate(templateName, branch, nodeLabel)
pipeline.runPipeline("properties.yaml", nodeLabel)

pipeline = loadPipelineTemplate(templateName, branch, nodeLabel)
//below lines are to execute custom steps before build stage
def customPreHookStep = {sh 'export JAVA_HOME=/opt/qualys/java/jdk8 && /opt/qualys/maven/apache-maven-3.6.3/bin/mvn dependency:purge-local-repository'}
//below lines are to execute custom steps before docker stage
//def customPostHookStep = {println "inside posthook"}

HooksHelper hook = new HooksHelper()
hook.addPreHook(StageName.BUILD, customPreHookStep)
//hook.addPostHook(StageName.BUILD_DOCKER_IMAGE, customPostHookStep)
pipeline.runPipeline("properties.yaml", nodeLabel,hook)