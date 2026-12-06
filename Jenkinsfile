
pipeline {
    agent any

    environment {
        DOCKER = 'C:\\Users\\MOUNIKA\\AppData\\Local\\Programs\\DockerDesktop\\resources\\bin\\docker.exe'
        DOCKER_COMPOSE = 'C:\\Users\\MOUNIKA\\AppData\\Local\\Programs\\DockerDesktop\\resources\\bin\\docker-compose.exe'
        IMAGE_NAME = 'student-management'
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build & Test') {
            steps {
                bat 'mvnw.cmd -B clean test'
            }
            post {
                always {
                    junit allowEmptyResults: true,
                        testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Package Application') {
            steps {
                bat 'mvnw.cmd -B package -DskipTests'
                archiveArtifacts artifacts: 'target/*.jar',
                    fingerprint: true
            }
        }

        stage('Build Docker Image') {
            steps {
                bat '"%DOCKER%" build -t %IMAGE_NAME%:%BUILD_NUMBER% -t %IMAGE_NAME%:latest .'
            }
        }     
stage('Deploy Application') {
    steps {
        withCredentials([
            file(credentialsId: 'student-management-env',
                 variable: 'ENV_FILE')
        ]) {
            bat '''
            copy /Y "%ENV_FILE%" ".env"
            if errorlevel 1 exit /b 1

            "%DOCKER_COMPOSE%" -H npipe:////./pipe/dockerDesktopLinuxEngine -p student-management up -d --build app

            if errorlevel 1 (
                del /Q ".env"
                exit /b 1
            )

            del /Q ".env"
            '''
        }
    }
}

    }

    post {
        success {
            echo 'CI/CD pipeline completed successfully!'
        }
        failure {
            echo 'Pipeline failed. Check Console Output.'
        }
    }
}
