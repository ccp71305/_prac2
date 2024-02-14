package com.inttra.mercury.cache.local;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.aopalliance.intercept.MethodInvocation;

import java.util.Arrays;
import java.util.List;

@EqualsAndHashCode(of = {"methodParamsCacheKey"})
@ToString
class MethodInvocationKeyWrapper {

    @Getter
    private List<Object> methodParamsCacheKey;

    @Getter
    private MethodInvocation interceptorMethodInvocation;

    public MethodInvocationKeyWrapper(MethodInvocation methodInvocation) {
        this.methodParamsCacheKey = Arrays.asList(methodInvocation.getArguments());
        this.interceptorMethodInvocation = methodInvocation;
    }

    public MethodInvocationKeyWrapper(List<Object> methodParamsCacheKey) {
        this.methodParamsCacheKey = methodParamsCacheKey;
    }

    public void dereferenceMethodInvocation() {
        this.interceptorMethodInvocation = null;
    }
}
