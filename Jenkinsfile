@Library("jenkins-libraries-v2@master")
import com.qualys.pipeline.*

def templateName = "generic-docker-template"
def branch = "master"
def nodeLabel = "oeljenkinsworker001"

pipeline = loadPipelineTemplate(templateName, branch, nodeLabel)
pipeline.runPipeline("properties.yaml", nodeLabel)