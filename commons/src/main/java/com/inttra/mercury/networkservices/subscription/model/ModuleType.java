package com.inttra.mercury.networkservices.subscription.model;

/**
 * ModuleType enumeration representing different business modules in the Mercury platform.
 * Defines the various modules for which subscriptions can be configured and managed,
 * covering logistics, documentation, and operational processes across the supply chain.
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
