package org.kenya.electoral.model;

/**
 * Represents a registered political party or coalition in Kenya.
 */
public class PoliticalParty {
    private long id;
    private String code;       // e.g. "UDA", "ODM", "KANU"
    private String name;       // e.g. "United Democratic Alliance (Kenya Kwanza)"
    private String colorHex;   // e.g. "#ffd700"
    private String logoSymbol; // FontAwesome icon class or image path
    private String secretaryGeneral;
    private String headquarters;
    private String status;     // e.g. "FULLY_REGISTERED", "PROVISIONAL"
    private long registeredAt;

    public PoliticalParty() {
        this.status = "FULLY_REGISTERED";
        this.registeredAt = System.currentTimeMillis();
    }

    public PoliticalParty(long id, String code, String name, String colorHex, String logoSymbol) {
        this(id, code, name, colorHex, logoSymbol, "Party Secretariat", "Nairobi, Kenya", "FULLY_REGISTERED");
    }

    public PoliticalParty(long id, String code, String name, String colorHex, String logoSymbol,
                          String secretaryGeneral, String headquarters, String status) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.colorHex = colorHex != null ? colorHex : "#0d2b45";
        this.logoSymbol = logoSymbol != null ? logoSymbol : "fa-landmark";
        this.secretaryGeneral = secretaryGeneral != null ? secretaryGeneral : "Party Secretariat";
        this.headquarters = headquarters != null ? headquarters : "Nairobi, Kenya";
        this.status = status != null ? status : "FULLY_REGISTERED";
        this.registeredAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public String getLogoSymbol() { return logoSymbol; }
    public void setLogoSymbol(String logoSymbol) { this.logoSymbol = logoSymbol; }

    public String getSecretaryGeneral() { return secretaryGeneral; }
    public void setSecretaryGeneral(String secretaryGeneral) { this.secretaryGeneral = secretaryGeneral; }

    public String getHeadquarters() { return headquarters; }
    public void setHeadquarters(String headquarters) { this.headquarters = headquarters; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(long registeredAt) { this.registeredAt = registeredAt; }
}
