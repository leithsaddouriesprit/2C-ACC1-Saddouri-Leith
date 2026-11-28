pipeline {
    agent any

    tools {
        jdk 'JAVA_HOME'
        maven 'M2_HOME'
        nodejs 'NodeJS-24'
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                sh 'mvn -B clean compile'
            }
        }

        stage('Tests') {
            steps {
                sh 'mvn -B test'
            }
        }

        stage('Frontend') {
            steps {
                dir('frontend') {
                    // sh s'exécute avec -e : la première commande en échec arrête le pipeline.
                    sh '''
                        node --version
                        npm --version
                        npm ci
                        npm run test:ci
                        npm run build
                    '''
                }
            }
        }

        stage('Rapports de couverture') {
            steps {
                // SonarQube ne doit jamais analyser sans les deux rapports de couverture.
                sh '''
                    test -s target/site/jacoco/jacoco.xml || {
                        echo "Rapport JaCoCo absent ou vide : target/site/jacoco/jacoco.xml"
                        exit 1
                    }
                    test -s frontend/coverage/frontend/lcov.info || {
                        echo "Rapport LCOV absent ou vide : frontend/coverage/frontend/lcov.info"
                        exit 1
                    }
                '''
            }
        }

        stage('SonarQube') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        export SONAR_TOKEN="$SONAR_AUTH_TOKEN"

                        mvn -B sonar:sonar \
                          -Dsonar.projectKey=2C-ACC1-Saddouri-Leith \
                          -Dsonar.projectVersion=0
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

        stage('Package') {
            steps {
                sh 'mvn -B package'
                archiveArtifacts artifacts: 'target/*.jar',
                    fingerprint: true
            }
        }
    }
}
