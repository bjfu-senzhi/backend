package edu.bjfu.senzhi.backend.classic;

/** JavaBean：封装一条经典 JDBC 演示观察记录。 */
public class ClassicObservation {
    private long id;
    private String speciesName;
    private String note;
    public ClassicObservation() {}
    public ClassicObservation(long id, String speciesName, String note) {
        this.id = id; this.speciesName = speciesName; this.note = note;
    }
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getSpeciesName() { return speciesName; }
    public void setSpeciesName(String speciesName) { this.speciesName = speciesName; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
