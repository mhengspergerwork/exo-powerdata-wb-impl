package org.szi.powerfc.dto;

public class IngestionResponse {
    private int inserts;
    private int updates;
    private int deletes;
    
    public IngestionResponse() {}
    
    public IngestionResponse(int inserts, int updates, int deletes) {
        this.inserts = inserts;
        this.updates = updates;
        this.deletes = deletes;
    }
    
    public int getInserts() {
        return inserts;
    }
    
    public void setInserts(int inserts) {
        this.inserts = inserts;
    }
    
    public int getUpdates() {
        return updates;
    }
    
    public void setUpdates(int updates) {
        this.updates = updates;
    }
    
    public int getDeletes() {
        return deletes;
    }
    
    public void setDeletes(int deletes) {
        this.deletes = deletes;
    }

}