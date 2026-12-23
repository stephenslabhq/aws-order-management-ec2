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
