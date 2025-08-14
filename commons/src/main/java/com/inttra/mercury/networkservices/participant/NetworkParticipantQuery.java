package com.inttra.mercury.networkservices.participant;

import com.google.common.collect.ImmutableMap;
import lombok.Builder;
import java.util.Map;

@Builder
public record NetworkParticipantQuery(String type, String globalId, String globalParentId, String name, String name1,
                                      String name2, String status, String inttraCompanyId, String carrierId,
                                      String scacCode, String networkFunctionCode) {

    private final static String TYPE = "type";
    private final static String GLOBAL_ID = "globalId";
    private final static String GLOBAL_PARENT_ID = "globalParentId";
    private final static String NAME = "name";
    private final static String NAME1 = "name1";
    private final static String NAME2 = "name2";
    private final static String STATUS = "status";
    private final static String INTTRA_COMPANY_ID = "inttraCompanyId";
    private final static String CARRIER_ID = "carrierId";
    private final static String SCAC_CODE = "scacCode";
    private final static String NETWORK_FUNCTION_CODE = "networkFunctionCode";

    public Map<String, String> toMap() {

        ImmutableMap.Builder<String, String> mapBuilder = ImmutableMap.builder();

        if (type != null) {
            mapBuilder.put(TYPE, type);
        }

        if (globalParentId != null) {
            mapBuilder.put(GLOBAL_PARENT_ID, globalParentId);
        }

        if (globalId != null) {
            mapBuilder.put(GLOBAL_ID, globalId);
        }

        if (name != null) {
            mapBuilder.put(NAME, name);
        }

        if (name1 != null) {

            mapBuilder.put(NAME1, name1);
        }

        if (name2 != null) {
            mapBuilder.put(NAME2, name2);
        }

        if (status != null) {
            mapBuilder.put(STATUS, status);
        }

        if (inttraCompanyId != null) {
            mapBuilder.put(INTTRA_COMPANY_ID, inttraCompanyId);
        }

        if (carrierId != null) {
            mapBuilder.put(CARRIER_ID, carrierId);
        }

        if (scacCode != null) {
            mapBuilder.put(SCAC_CODE, scacCode);
        }

        if (networkFunctionCode != null) {
            mapBuilder.put(NETWORK_FUNCTION_CODE, networkFunctionCode);
        }

        return mapBuilder.build();
    }
}
