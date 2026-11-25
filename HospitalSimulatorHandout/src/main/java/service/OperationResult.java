package service;

public final class OperationResult {
    private final boolean success;
    private final String message;
    private final int patientCount;
    private final int staffCount;
    private final int waitingCount;
    private final int careRecordCount;
    private final int locationCount;
    private final int connectionCount;

    private OperationResult(boolean success, String message, int patientCount, int staffCount, int waitingCount,
                            int careRecordCount, int locationCount, int connectionCount) {
        this.success = success;
        this.message = message;
        this.patientCount = patientCount;
        this.staffCount = staffCount;
        this.waitingCount = waitingCount;
        this.careRecordCount = careRecordCount;
        this.locationCount = locationCount;
        this.connectionCount = connectionCount;
    }

    public static OperationResult success(String message, int patientCount, int staffCount, int waitingCount,
                                          int careRecordCount, int locationCount, int connectionCount) {
        return new OperationResult(true, message, patientCount, staffCount, waitingCount, careRecordCount,
                locationCount, connectionCount);
    }

    public static OperationResult failure(String message) {
        return new OperationResult(false, message, 0, 0, 0, 0, 0, 0);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public int getPatientCount() {
        return patientCount;
    }

    public int getStaffCount() {
        return staffCount;
    }

    public int getWaitingCount() {
        return waitingCount;
    }

    public int getCareRecordCount() {
        return careRecordCount;
    }

    public int getLocationCount() {
        return locationCount;
    }

    public int getConnectionCount() {
        return connectionCount;
    }

    @Override
    public String toString() {
        return message;
    }
}
