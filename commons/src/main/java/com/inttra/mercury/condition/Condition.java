package com.inttra.mercury.condition;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
public class Condition<T extends Enum, V extends Enum> {

    @NotNull
    private T targetType;

    @NotNull
    private Operator operator;

    @NotNull
    private V valueType;

    @NotEmpty
    private List<String> values;

}
