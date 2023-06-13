package com.inttra.mercury.dynamo.respository.id;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DynamoHashAndSortKeyImpl<T, U> implements DynamoHashAndSortKey<T, U> {

	private T hashKey;
	
	private U sortKey;
}
