pipeline {
    agent any

    tools {
        jdk 'Java21'
    }

    environment {
        SONARQUBE_ENV = 'SonarQube'
        NEXUS_CREDENTIALS = 'nexus-credentials'
        AWS_REGION = 'eu-west-2'
        ECR_REGISTRY = '081210442423.dkr.ecr.eu-west-2.amazonaws.com'
        ECR_REPOSITORY = 'aws-order-management-ec2/dev'
        IMAGE_TAG = "build-${BUILD_NUMBER}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Compile') {
            steps {
                sh './mvnw -B clean compile'
            }
        }

        stage('Unit Tests') {
            steps {
                sh './mvnw -B test'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml',
                          allowEmptyResults: false
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv("${SONARQUBE_ENV}") {
                    sh '''
                        ./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar \
                          -Dsonar.projectKey=aws-order-management-ec2 \
                          -Dsonar.projectName="AWS Order Management Platform"
                    '''
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Publish to Nexus') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: "${NEXUS_CREDENTIALS}",
                        usernameVariable: 'NEXUS_USERNAME',
                        passwordVariable: 'NEXUS_PASSWORD'
                    )
                ]) {
                    sh '''
                        SETTINGS_FILE=$(mktemp)

                        trap 'rm -f "$SETTINGS_FILE"' EXIT

                        cat > "$SETTINGS_FILE" <<EOF
<settings>
  <servers>
    <server>
      <id>nexus-releases</id>
      <username>${NEXUS_USERNAME}</username>
      <password>${NEXUS_PASSWORD}</password>
    </server>
    <server>
      <id>nexus-snapshots</id>
      <username>${NEXUS_USERNAME}</username>
      <password>${NEXUS_PASSWORD}</password>
    </server>
  </servers>
</settings>
EOF

                        chmod 600 "$SETTINGS_FILE"

                        ./mvnw -B \
                          -s "$SETTINGS_FILE" \
                          deploy \
                          -DskipTests
                    '''
                }
            }
        }

        stage('Build Docker Image') {
            steps {
                sh '''
                    docker build \
                      -t ${ECR_REGISTRY}/${ECR_REPOSITORY}:${IMAGE_TAG} .
                '''
            }
        }

        stage('Trivy Security Scan') {
            steps {
                sh '''
                    trivy image \
                      --scanners vuln \
                      --severity HIGH,CRITICAL \
                      --exit-code 0 \
                      --format table \
                      --output trivy-image-report.txt \
                      ${ECR_REGISTRY}/${ECR_REPOSITORY}:${IMAGE_TAG}
                '''
            }
            post {
                always {
                    archiveArtifacts artifacts: 'trivy-image-report.txt',
                                     fingerprint: true
                }
            }
        }

        stage('Development Security Approval') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    input message: '''
                    DEVELOPMENT RELEASE RISK ACCEPTANCE

                    Trivy has identified outstanding HIGH/CRITICAL
                    Java dependency vulnerabilities.

                    Alpine operating-system findings: RESOLVED.
                    Java dependency findings: OUTSTANDING.

                    This approval is limited to the temporary
                    development portfolio environment.

                    Do not approve production deployment.
                    ''',
                    ok: 'Accept development risk and continue'
                }
            }
        }

        stage('Push to Amazon ECR') {
            steps {
                sh '''
                    aws ecr get-login-password --region ${AWS_REGION} |
                    docker login \
                      --username AWS \
                      --password-stdin ${ECR_REGISTRY}

                    docker push \
                      ${ECR_REGISTRY}/${ECR_REPOSITORY}:${IMAGE_TAG}

                    docker logout ${ECR_REGISTRY}
                '''
            }
        }

        stage('Package Deployment') {
            steps {
                sh '''
                    set -e

                    printf '%s\\n' "${IMAGE_TAG}" > deployment/image-tag

                    python3 - <<'PY'
import pathlib
import zipfile

root = pathlib.Path.cwd()
bundle = root / "deployment-bundle.zip"

with zipfile.ZipFile(bundle, "w", zipfile.ZIP_DEFLATED) as archive:
    archive.write(root / "appspec.yml", "appspec.yml")

    for path in sorted((root / "deployment").rglob("*")):
        if path.is_file():
            archive.write(path, path.relative_to(root).as_posix())

print(f"Created deployment bundle: {bundle}")
PY

                    python3 -m zipfile -l deployment-bundle.zip
                '''

                archiveArtifacts artifacts: 'deployment-bundle.zip',
                                 fingerprint: true
            }
        }

        stage('Upload Deployment Bundle') {
            steps {
                sh '''
                    set -e

                    aws s3 cp deployment-bundle.zip \
                        s3://aws-order-management-ec2-dev-artifacts-081210442423/deployments/${BUILD_NUMBER}/deployment-bundle.zip \
                        --region ${AWS_REGION}
                '''
            }
        }

        stage('Deploy to Development') {
            steps {
                script {
                    def deploymentId = sh(
                        script: '''
                            aws deploy create-deployment \
                                --application-name aws-order-management-ec2-dev-cicd-application \
                                --deployment-group-name aws-order-management-ec2-dev-cicd-deployment-group \
                                --s3-location bucket=aws-order-management-ec2-dev-artifacts-081210442423,key=deployments/${BUILD_NUMBER}/deployment-bundle.zip,bundleType=zip \
                                --description "Order Management ${IMAGE_TAG}" \
                                --region ${AWS_REGION} \
                                --query deploymentId \
                                --output text
                        ''',
                        returnStdout: true
                    ).trim()

                    echo "CodeDeploy deployment ID: ${deploymentId}"

                    timeout(time: 15, unit: 'MINUTES') {
                        waitUntil {
                            def status = sh(
                                script: """
                                    aws deploy get-deployment \
                                        --deployment-id ${deploymentId} \
                                        --region ${AWS_REGION} \
                                        --query deploymentInfo.status \
                                        --output text
                                """,
                                returnStdout: true
                            ).trim()

                            echo "CodeDeploy status: ${status}"

                            if (status == 'Failed' || status == 'Stopped') {
                                error("CodeDeploy deployment ${status}")
                            }

                            return status == 'Succeeded'
                        }
                    }
                }
            }
        }
    }

    post {
        always {
            echo 'CI pipeline execution completed.'
        }
        success {
            echo 'Build, quality analysis and artifact publication succeeded.'
        }
        failure {
            echo 'Pipeline failed. Review the stage logs.'
        }
    }
}
