
pipeline {
    agent any

    environment {
        TOMCAT_URL = 'http://localhost:8081'
        APP_CONTEXT = '/ubuntu-system-monitor'
    }

    stages {

        stage('Checkout') {
            steps {
                echo 'Checking out source code from GitHub'
                checkout scm
            }
        }

        stage('Verify Environment') {
            steps {
                echo 'Checking Java and Maven versions'
                sh 'java -version'
                sh 'mvn -version'
            }
        }

        stage('Build and Test') {
            steps {
                echo 'Building application and running tests'
                sh 'mvn -B clean verify'
            }
        }

        stage('Archive WAR') {
            steps {
                echo 'Archiving generated WAR file'
                archiveArtifacts(
                    artifacts: 'target/ubuntu-system-monitor.war',
                    fingerprint: true
                )
            }
        }

        stage('Deploy to Tomcat') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'tomcat-manager-credentials',
                        usernameVariable: 'TOMCAT_USER',
                        passwordVariable: 'TOMCAT_PASSWORD'
                    )
                ]) {
                    sh '''
                        set -eu

                        curl --fail --silent --show-error \
                        --user "$TOMCAT_USER:$TOMCAT_PASSWORD" \
                        --upload-file target/ubuntu-system-monitor.war \
                        "$TOMCAT_URL/manager/text/deploy?path=$APP_CONTEXT&update=true"
                    '''
                }
            }
        }

        stage('Verify Deployment') {
            steps {
                echo 'Verifying application deployment'

                sh '''
                    curl --fail --silent --show-error \
                    "$TOMCAT_URL$APP_CONTEXT/"
                '''
            }
        }
    }

    post {
        always {
            junit(
                testResults: 'target/surefire-reports/*.xml',
                allowEmptyResults: true
            )
        }

        success {
            echo 'CI/CD Pipeline completed successfully!'
        }

        failure {
            echo 'CI/CD Pipeline failed. Check the console output.'
        }
    }
}
