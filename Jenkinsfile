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

    environment {
        BACKEND_IMAGE = 'leithsaddouri/backend-app:latest'
        FRONTEND_IMAGE = 'frontend-app:latest'
        DOCKER_NETWORK = 'devops-network'
        MYSQL_IMAGE = 'mysql:8.4.13.1'
        MYSQL_VOLUME = 'mysql_devops_data'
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
                sh '''
                    test -s target/site/jacoco/jacoco.xml || {
                        echo "Rapport JaCoCo absent ou vide"
                        exit 1
                    }

                    test -s frontend/coverage/frontend/lcov.info || {
                        echo "Rapport LCOV absent ou vide"
                        exit 1
                    }
                '''
            }
        }

        stage('SonarQube') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        set +x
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

        stage('Docker Build') {
            steps {
                sh '''
                    docker build -t backend-app:latest .
                    docker build -t "$FRONTEND_IMAGE" frontend
                '''
            }
        }

        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKERHUB_USER',
                    passwordVariable: 'DOCKERHUB_TOKEN'
                )]) {
                    sh '''
                        set +x
                        export DOCKER_CONFIG="$(mktemp -d)"
                        trap 'rm -rf "$DOCKER_CONFIG"' EXIT

                        printf '%s' "$DOCKERHUB_TOKEN" |
                            docker login --username "$DOCKERHUB_USER" --password-stdin

                        docker tag backend-app:latest "$BACKEND_IMAGE"
                        docker push "$BACKEND_IMAGE"
                    '''
                }
            }
        }

        stage('Deploiement MySQL') {
            steps {
                timeout(time: 3, unit: 'MINUTES') {
                    withCredentials([string(
                        credentialsId: 'mysql-root-password',
                        variable: 'DB_PASSWORD'
                    )]) {
                        sh '''
                            set +x

                            if ! docker network inspect "$DOCKER_NETWORK" >/dev/null 2>&1; then
                                docker network create "$DOCKER_NETWORK"
                            fi

                            if docker container inspect mysql >/dev/null 2>&1; then
                                docker start mysql
                            else
                                docker volume create "$MYSQL_VOLUME"
                                export MYSQL_ROOT_PASSWORD="$DB_PASSWORD"

                                docker run -d \
                                    --name mysql \
                                    --network "$DOCKER_NETWORK" \
                                    --restart unless-stopped \
                                    -p 127.0.0.1:3306:3306 \
                                    -v "$MYSQL_VOLUME:/var/lib/mysql" \
                                    -e MYSQL_ROOT_PASSWORD \
                                    -e MYSQL_DATABASE=test_db \
                                    -e MYSQL_ROOT_HOST='%' \
                                    "$MYSQL_IMAGE"
                            fi

                            if ! docker network inspect "$DOCKER_NETWORK" \
                                --format '{{range .Containers}}{{println .Name}}{{end}}' |
                                grep -Fxq mysql; then
                                docker network connect "$DOCKER_NETWORK" mysql
                            fi

                            export MYSQL_PWD="$DB_PASSWORD"
                            tentative=0

                            until docker exec -e MYSQL_PWD mysql \
                                mysql --protocol=tcp --host=127.0.0.1 \
                                --user=root --database=test_db \
                                --execute='SELECT 1' >/dev/null 2>&1; do

                                tentative=$((tentative + 1))

                                if [ "$tentative" -ge 60 ]; then
                                    docker logs --tail 80 mysql
                                    echo "MySQL indisponible ou identifiants incorrects"
                                    exit 1
                                fi

                                sleep 2
                            done

                            echo "MySQL est pret"
                        '''
                    }
                }
            }
        }

        stage('Deploiement backend-app') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKERHUB_USER',
                        passwordVariable: 'DOCKERHUB_TOKEN'
                    ),
                    string(
                        credentialsId: 'mysql-root-password',
                        variable: 'DB_PASSWORD'
                    )
                ]) {
                    sh '''
                        set +x
                        export DOCKER_CONFIG="$(mktemp -d)"
                        trap 'rm -rf "$DOCKER_CONFIG"' EXIT

                        printf '%s' "$DOCKERHUB_TOKEN" |
                            docker login --username "$DOCKERHUB_USER" --password-stdin

                        docker pull "$BACKEND_IMAGE"

                        if docker container inspect backend-app >/dev/null 2>&1; then
                            docker stop backend-app
                            docker rm backend-app
                        fi

                        export SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"

                        docker run -d \
                            --name backend-app \
                            --network "$DOCKER_NETWORK" \
                            --restart unless-stopped \
                            -p 8082:8082 \
                            -e SPRING_DATASOURCE_URL='jdbc:mysql://mysql:3306/test_db?createDatabaseIfNotExist=true' \
                            -e SPRING_DATASOURCE_USERNAME=root \
                            -e SPRING_DATASOURCE_PASSWORD \
                            -e APP_CORS_ALLOWED_ORIGINS='http://localhost:4200,http://localhost:8083' \
                            "$BACKEND_IMAGE"
                    '''
                }
            }
        }

        stage('Deploiement frontend-app') {
            steps {
                sh '''
                    if docker container inspect frontend-app >/dev/null 2>&1; then
                        docker stop frontend-app
                        docker rm frontend-app
                    fi

                    docker run -d \
                        --name frontend-app \
                        --network "$DOCKER_NETWORK" \
                        --restart unless-stopped \
                        -p 8083:8083 \
                        "$FRONTEND_IMAGE"
                '''
            }
        }

        stage('Verification du deploiement') {
            steps {
                timeout(time: 3, unit: 'MINUTES') {
                    sh '''
                        tentative=0

                        until curl -fsS --max-time 2 http://localhost:8082/entreprise/all >/dev/null &&
                            curl -fsS --max-time 2 http://localhost:8083/ >/dev/null; do

                            tentative=$((tentative + 1))

                            if [ "$tentative" -ge 30 ]; then
                                echo "Les applications ne repondent pas correctement"
                                exit 1
                            fi

                            sleep 2
                        done

                        curl -fsS --max-time 5 http://localhost:8083/equipes >/dev/null

                        docker ps
                        docker logs --tail 80 backend-app
                        docker logs --tail 30 frontend-app

                        echo "Backend et frontend accessibles : deploiement reussi"
                    '''
                }
            }
        }
    }

    post {
        failure {
            sh(returnStatus: true, script: '''
                docker ps -a

                if docker container inspect backend-app >/dev/null 2>&1; then
                    docker logs --tail 80 backend-app
                fi

                if docker container inspect frontend-app >/dev/null 2>&1; then
                    docker logs --tail 30 frontend-app
                fi
            ''')
        }
    }
}
