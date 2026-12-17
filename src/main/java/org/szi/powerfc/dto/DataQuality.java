package org.szi.powerfc.dto;

public enum DataQuality {
    ORIGINAL,    // Value from provider data
    CHANGED,     // Value modified during processing
    IMPUTED      // Value filled using forward-filling imputation
}