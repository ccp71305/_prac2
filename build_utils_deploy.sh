$M2_HOME/bin/mvn clean verify package -pl utils\local-dynamodb -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./utils/local-dynamodb/flattened_pom.xml -Dfile=utils/local-dynamodb/target/local-dynamodb-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn clean verify package -pl utils\local-elasticsearch -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./utils/local-elasticsearch/flattened_pom.xml -Dfile=utils/local-elasticsearch/target/local-elasticsearch-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn verify package -pl metrics-datadog-parent/dropwizard-metrics-datadog -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./metrics-datadog-parent/dropwizard-metrics-datadog/flattened_pom.xml -Dfile=metrics-datadog-parent/dropwizard-metrics-datadog/target/dropwizard-metrics-datadog-4.0.1.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi