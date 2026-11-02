package org.kenya.electoral.model;

/**
 * Represents an electoral position/seat within an election.
 */
public class Position {
    private long id;
    private long electionId;
    private String positionCode; // e.g. "PRES", "GOV", "SEN", "WOMAN_REP", "MP", "MCA"
    private String title;        // e.g. "President of the Republic of Kenya"
    private int displayOrder;
    private int maxSelections;
    private String ballotColor;  // e.g. "#f59e0b"
    private String iconClass;    // e.g. "fa-landmark-flag"

    public Position() {
        this.maxSelections = 1;
        this.displayOrder = 1;
        this.ballotColor = "#0284c7";
        this.iconClass = "fa-check-to-slot";
    }

    public Position(long id, long electionId, String positionCode, String title, int displayOrder, int maxSelections) {
        this(id, electionId, positionCode, title, displayOrder, maxSelections, "#0284c7", "fa-check-to-slot");
    }

    public Position(long id, long electionId, String positionCode, String title, int displayOrder, int maxSelections,
                    String ballotColor, String iconClass) {
        this.id = id;
        this.electionId = electionId;
        this.positionCode = positionCode;
        this.title = title;
        this.displayOrder = displayOrder;
        this.maxSelections = maxSelections;
        this.ballotColor = ballotColor != null ? ballotColor : "#0284c7";
        this.iconClass = iconClass != null ? iconClass : "fa-check-to-slot";
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getElectionId() { return electionId; }
    public void setElectionId(long electionId) { this.electionId = electionId; }

    public String getPositionCode() { return positionCode; }
    public void setPositionCode(String positionCode) { this.positionCode = positionCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public int getMaxSelections() { return maxSelections; }
    public void setMaxSelections(int maxSelections) { this.maxSelections = maxSelections; }

    public String getBallotColor() { return ballotColor; }
    public void setBallotColor(String ballotColor) { this.ballotColor = ballotColor; }

    public String getIconClass() { return iconClass; }
    public void setIconClass(String iconClass) { this.iconClass = iconClass; }
}
