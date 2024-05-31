$M2_HOME/bin/mvn clean verify package -pl utils\local-dynamodb -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./utils/local-dynamodb/flattened_pom.xml -Dfile=utils/local-dynamodb/target/local-dynamodb-${release}.jar -DrepositoryId=inttra-maven -Durl=https://ci.inttra.com/maven2;
fi
$M2_HOME/bin/mvn clean verify package -pl utils\local-elasticsearch -am;
if [[ $PUBLISH == true ]]; then
  $M2_HOME/bin/mvn deploy:deploy-file -DpomFile=./utils/local-elasticsearch/flattened_pom.xml -Dfile=utils/local-elasticsearch/target/local-elasticsearch-${release}.jar -DrepositoryId=inttra-maven -Durl=https://ci.inttra.com/maven2;
fi
