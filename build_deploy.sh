$M2_HOME/bin/mvn clean verify package -pl cloud-sdk-api -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./cloud-sdk-api/flattened_pom.xml -Dfile=cloud-sdk-api/target/cloud-sdk-api-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn clean verify package -pl cloud-sdk-aws -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./cloud-sdk-aws/flattened_pom.xml -Dfile=cloud-sdk-aws/target/cloud-sdk-aws-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn verify package -pl commons -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./commons/flattened_pom.xml -Dfile=commons/target/commons-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn verify package -pl dynamo-integration-test -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./dynamo-integration-test/flattened_pom.xml -Dfile=dynamo-integration-test/target/dynamo-integration-test-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn verify package -pl dynamo-client -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./dynamo-client/flattened_pom.xml -Dfile=dynamo-client/target/dynamo-client-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
$M2_HOME/bin/mvn clean verify package -pl email-sender -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./email-sender/flattened_pom.xml -Dfile=email-sender/target/email-sender-${release}.jar -DrepositoryId=inttra-maven -Durl=https://inttra-ci.dev.e2open.com/maven2;
fi
