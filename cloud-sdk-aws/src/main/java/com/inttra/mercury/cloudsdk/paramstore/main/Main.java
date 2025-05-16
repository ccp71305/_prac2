package com.inttra.mercury.cloudsdk.paramstore.main;

//For experimenting and testing only. Do not push to production

import com.inttra.mercury.cloudsdk.paramstore.api.Parameter;
import com.inttra.mercury.cloudsdk.paramstore.api.ParameterStore;
import com.inttra.mercury.cloudsdk.paramstore.model.ParameterType;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {
    private final ParameterStore parameterStore;
    private final String configPath;
    
    public Main(ParameterStore parameterStore, String configPath) {
        this.parameterStore = parameterStore;
        this.configPath = configPath;
    }
    
    public String getConfigValue(String key) {
        Parameter parameter = parameterStore.getParameter(configPath + "/" + key);
        return parameter.getValue();
    }
    
    public void setConfigValue(String key, String value) {
        parameterStore.putParameter(configPath + "/" + key, value, ParameterType.STRING, true);
    }
    
    public Map<String, String> getAllConfigurations() {
        List<Parameter> parameters = parameterStore.getParametersByPath(configPath, true, false);
        return parameters.stream()
            .collect(Collectors.toMap(
                param -> param.getName().substring(configPath.length() + 1),
                Parameter::getValue
            ));
    }
}
