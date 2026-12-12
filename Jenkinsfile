pipeline {
    agent any

    tools {
        jdk 'JAVA_HOME'
        maven 'M2_HOME'
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timestamps()
    }

    environment {
        BACKEND_REPOSITORY = 'leithsaddouri/backend-app'
        BACKEND_IMAGE = 'leithsaddouri/backend-app:latest'

        // Variables conservées pour les anciennes étapes Docker.
        DOCKER_NETWORK = 'devops-network'
        MYSQL_IMAGE = 'mysql:8.4.13.1'
        MYSQL_VOLUME = 'mysql_devops_data'
    }

    stages {
        stage('Checkout') {
            steps {
                deleteDir()
                checkout scm

                script {
                    env.SOURCE_REVISION = sh(
                        script: 'git rev-parse HEAD',
                        returnStdout: true
                    ).trim()

                    currentBuild.description =
                        "Backend — ${env.SOURCE_REVISION.take(12)}"

                    echo "Commit commun : ${env.SOURCE_REVISION}"
                }
            }
        }

        stage('Verification acces Kubernetes') {
            steps {
                timeout(time: 1, unit: 'MINUTES') {
                    withCredentials([
                        file(
                            credentialsId: 'kubeconfig-devops',
                            variable: 'KUBECONFIG'
                        )
                    ]) {
                        sh '''
                            set +x

                            identite="$(kubectl auth whoami \
                                -o jsonpath='{.status.userInfo.username}')"

                            if [ "$identite" != "jenkins-devops" ]; then
                                echo "Identite Kubernetes incorrecte : $identite"
                                exit 1
                            fi

                            echo "Identite Kubernetes validee : $identite"

                            kubectl auth can-i create deployments.apps \
                                -n devops

                            kubectl get pods -n devops
                        '''
                    }
                }
            }
        }

        stage('CI backend et frontend') {
            parallel {
                stage('Backend') {
                    stages {
                        stage('Build backend') {
                            steps {
                                sh 'mvn -B clean compile'
                            }
                        }

                        stage('Tests backend') {
                            steps {
                                sh 'mvn -B test'
                            }
                        }

                        stage('Rapport JaCoCo') {
                            steps {
                                sh '''
                                    test -s target/site/jacoco/jacoco.xml || {
                                        echo "Rapport JaCoCo absent ou vide"
                                        exit 1
                                    }
                                '''

                                archiveArtifacts(
                                    artifacts: 'target/site/jacoco/jacoco.xml',
                                    fingerprint: true
                                )
                            }
                        }

                        stage('SonarQube backend') {
                            steps {
                                withSonarQubeEnv(
                                    installationName: 'SonarQube',
                                    credentialsId: 'sonarqube-backend-token'
                                ) {
                                    sh '''
                                        set +x
                                        export SONAR_TOKEN="$SONAR_AUTH_TOKEN"

                                        mvn -B sonar:sonar \
                                            -Dsonar.projectKey=2C-ACC1-Saddouri-Leith-backend \
                                            -Dsonar.projectName="Backend - Leith" \
                                            -Dsonar.projectVersion=0 \
                                            -Dsonar.scm.revision="$SOURCE_REVISION"
                                    '''
                                }
                            }
                        }

                        stage('Quality Gate backend') {
                            steps {
                                timeout(time: 5, unit: 'MINUTES') {
                                    waitForQualityGate(
                                        abortPipeline: true,
                                        credentialsId: 'sonarqube-backend-token'
                                    )
                                }
                            }
                        }

                        stage('Package backend') {
                            steps {
                                sh 'mvn -B package'

                                archiveArtifacts(
                                    artifacts: 'target/*.jar',
                                    fingerprint: true
                                )
                            }
                        }

                        stage('Docker Build backend') {
                            steps {
                                sh '''
                                    docker build \
                                        -t backend-app:latest \
                                        -t "$BACKEND_REPOSITORY:$SOURCE_REVISION" \
                                        .
                                '''
                            }
                        }
                    }
                }

                stage('Pipeline frontend') {
                    steps {
                        build(
                            job: 'Rendu-Leith-Frontend',
                            parameters: [
                                booleanParam(
                                    name: 'DEPLOY_ONLY',
                                    value: false
                                ),
                                string(
                                    name: 'SOURCE_COMMIT',
                                    value: env.SOURCE_REVISION
                                )
                            ],
                            wait: true,
                            propagate: true
                        )
                    }
                }
            }
        }

        stage('Docker Push backend') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKERHUB_USER',
                        passwordVariable: 'DOCKERHUB_TOKEN'
                    )
                ]) {
                    sh '''
                        set +x
                        export DOCKER_CONFIG="$(mktemp -d)"
                        trap 'rm -rf "$DOCKER_CONFIG"' EXIT

                        printf '%s' "$DOCKERHUB_TOKEN" |
                            docker login \
                                --username "$DOCKERHUB_USER" \
                                --password-stdin

                        docker push "$BACKEND_REPOSITORY:$SOURCE_REVISION"

                        docker tag \
                            "$BACKEND_REPOSITORY:$SOURCE_REVISION" \
                            "$BACKEND_IMAGE"

                        docker push "$BACKEND_IMAGE"
                    '''
                }
            }
        }

        stage('Deploiement Kubernetes backend-app') {
            steps {
                timeout(time: 12, unit: 'MINUTES') {
                    withCredentials([
                        file(
                            credentialsId: 'kubeconfig-devops',
                            variable: 'KUBECONFIG'
                        )
                    ]) {
                        sh '''
                            set +x
                            set -eu

                            identite="$(kubectl auth whoami -o jsonpath='{.status.userInfo.username}')"
                            test "$identite" = 'jenkins-devops'

                            kubectl auth can-i patch deployments.apps -n devops

                            kubectl rollout status deployment/mysql \
                                -n devops --timeout=120s

                            etat_volume="$(kubectl get pvc mysql-pvc -n devops \
                                -o jsonpath='{.status.phase}')"

                            if [ "$etat_volume" != 'Bound' ]; then
                                echo "Le volume MySQL n'est pas Bound."
                                exit 1
                            fi

                            rendu_dir="$(mktemp -d)"
                            trap 'rm -rf "$rendu_dir"' EXIT

                            kubectl set image --local \
                                -f k8s-app/06-backend-deployment.yaml \
                                backend="$BACKEND_REPOSITORY:$SOURCE_REVISION" \
                                -o yaml > "$rendu_dir/deployment.yaml"

                            kubectl apply --dry-run=server \
                                -f k8s-app/05-backend-config.yaml \
                                -f k8s-app/07-backend-service.yaml \
                                -f "$rendu_dir/deployment.yaml"

                            kubectl apply \
                                -f k8s-app/05-backend-config.yaml \
                                -f k8s-app/07-backend-service.yaml \
                                -f "$rendu_dir/deployment.yaml"

                            if ! kubectl rollout status deployment/backend-app \
                                -n devops --timeout=600s; then
                                kubectl get pods -n devops -l app=backend-app -o wide || true
                                kubectl describe deployment/backend-app -n devops || true
                                kubectl get events -n devops \
                                    --sort-by=.metadata.creationTimestamp || true
                                kubectl logs -n devops deployment/backend-app \
                                    -c backend --all-pods=true --tail=80 || true
                                exit 1
                            fi

                            image_deployee="$(kubectl get deployment backend-app \
                                -n devops \
                                -o jsonpath='{.spec.template.spec.containers[?(@.name=="backend")].image}')"

                            test "$image_deployee" = "$BACKEND_REPOSITORY:$SOURCE_REVISION"
                            echo "Image deployee : $image_deployee"

                            kubectl get pods,services -n devops -l app=backend-app
                        '''
                    }
                }
            }
        }

        stage('Verification Kubernetes backend-app') {
            steps {
                timeout(time: 3, unit: 'MINUTES') {
                    withCredentials([
                        file(
                            credentialsId: 'kubeconfig-devops',
                            variable: 'KUBECONFIG'
                        )
                    ]) {
                        sh '''
                            set +x
                            set -eu

                            controle_dir="$(mktemp -d)"

                            kubectl port-forward \
                                -n devops \
                                --address=127.0.0.1 \
                                service/backend-app :8082 \
                                > "$controle_dir/port-forward.log" 2>&1 &

                            forward_pid=$!
                            trap 'kill "$forward_pid" 2>/dev/null || true; rm -rf "$controle_dir"' EXIT

                            port_local=''
                            tentative=0

                            while [ -z "$port_local" ]; do
                                if ! kill -0 "$forward_pid" 2>/dev/null; then
                                    cat "$controle_dir/port-forward.log"
                                    exit 1
                                fi

                                port_local="$(awk '
                                    /^Forwarding from 127[.]0[.]0[.]1:/ {
                                        split($3, adresse, ":")
                                        print adresse[2]
                                        exit
                                    }
                                ' "$controle_dir/port-forward.log")"

                                tentative=$((tentative + 1))

                                if [ "$tentative" -ge 30 ] && [ -z "$port_local" ]; then
                                    cat "$controle_dir/port-forward.log"
                                    echo "Ouverture du port de verification impossible."
                                    exit 1
                                fi

                                if [ -z "$port_local" ]; then
                                    sleep 1
                                fi
                            done

                            type_reponse="$(curl -fsS \
                                --connect-timeout 3 \
                                --max-time 15 \
                                --retry 5 \
                                --retry-delay 2 \
                                --retry-connrefused \
                                -o "$controle_dir/api.json" \
                                -w '%{content_type}' \
                                "http://127.0.0.1:$port_local/entreprise/all")"

                            case "$type_reponse" in
                                application/json*) ;;
                                *)
                                    echo "Reponse API inattendue : $type_reponse"
                                    exit 1
                                    ;;
                            esac

                            test -s "$controle_dir/api.json"
                            echo "Backend Kubernetes accessible et reponse JSON validee."

                            kubectl logs -n devops deployment/backend-app \
                                -c backend --all-pods=true --tail=40
                        '''
                    }
                }
            }
        }

        stage('CD frontend Kubernetes') {
            steps {
                build(
                    job: 'Rendu-Leith-Frontend',
                    parameters: [
                        string(
                            name: 'SOURCE_COMMIT',
                            value: env.SOURCE_REVISION
                        ),
                        booleanParam(
                            name: 'DEPLOY_ONLY',
                            value: true
                        )
                    ],
                    wait: true,
                    propagate: true
                )
            }
        }

        /*
         * Anciennes étapes de déploiement Docker direct.
         * Conservées pour présenter le travail de l'atelier CD.
         * Le déploiement actif est désormais assuré par Kubernetes.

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
                            docker login \
                                --username "$DOCKERHUB_USER" \
                                --password-stdin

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

        stage('Verification Docker backend') {
            steps {
                timeout(time: 3, unit: 'MINUTES') {
                    sh '''
                        tentative=0

                        until curl -fsS --max-time 2 \
                            http://localhost:8082/entreprise/all >/dev/null; do

                            tentative=$((tentative + 1))

                            if [ "$tentative" -ge 30 ]; then
                                docker logs --tail 80 backend-app
                                echo "Backend indisponible"
                                exit 1
                            fi

                            sleep 2
                        done

                        docker ps
                        docker logs --tail 80 backend-app
                    '''
                }
            }
        }

        */
    }

    post {
        success {
            echo 'Backend et frontend validés, publiés et déployés dans Kubernetes pour le même commit.'
        }

        failure {
            echo 'Pipeline en échec : consulter la première étape en erreur et le job frontend associé.'
        }
    }
}