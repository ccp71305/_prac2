package com.inttra.mercury.dynamo.respository.id;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DynamoHashKeyImpl<T> implements DynamoHashKey<T> {

	private T hashKey;

}
