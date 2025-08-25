package com.inttra.mercury.networkservices.optionalvalidation.model;

/**
 * Enumeration defining the supported module types for optional validation.
 * Represents different business modules within the Mercury platform that can
 * have specific validation rules applied to them.
 */
public enum ModuleType {
    BillOfLading,
    Booking,
    ContainerAllocationManagement,
    ContainerEvent,
    eInvoice,
    OceanSchedule,
    ShippingInstruction,
    Network,
    Pipeline,
    Rates,
    TxReport,
    InternalSystems,
    WebBL;
}