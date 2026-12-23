pipeline {
    agent any

    tools {
        jdk 'Java21'
    }

    environment {
        SONARQUBE_ENV = 'SonarQube'
        NEXUS_CREDENTIALS = 'nexus-credentials'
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
