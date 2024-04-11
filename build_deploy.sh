$M2_HOME/bin/mvn verify package -pl metrics-datadog-parent/dropwizard-metrics-datadog -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./metrics-datadog-parent/dropwizard-metrics-datadog/flattened_pom.xml -Dfile=metrics-datadog-parent/dropwizard-metrics-datadog/target/dropwizard-metrics-datadog-4.0.1.jar -DrepositoryId=inttra-maven -Durl=https://ci.inttra.com/maven2;
fi
$M2_HOME/bin/mvn verify package -pl commons -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./commons/flattened_pom.xml -Dfile=commons/target/commons-${release}.jar -DrepositoryId=inttra-maven -Durl=https://ci.inttra.com/maven2;
fi
$M2_HOME/bin/mvn verify package -pl dynamo-client -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./dynamo-client/flattened_pom.xml -Dfile=dynamo-client/target/dynamo-client-${release}.jar -DrepositoryId=inttra-maven -Durl=https://ci.inttra.com/maven2;
fi
$M2_HOME/bin/mvn clean verify package -pl email-sender -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./email-sender/flattened_pom.xml -Dfile=email-sender/target/email-sender-${release}.jar -DrepositoryId=inttra-maven -Durl=https://ci.inttra.com/maven2;
fi
