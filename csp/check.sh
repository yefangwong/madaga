mvn clean verify sonar:sonar \
  -Dsonar.projectKey=madaga \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.login=${SONAR_TOKEN:-} \
  -Dmaven.test.skip=true
