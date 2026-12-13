package com.emotrix.emotion;

/** Input channels. Weights encode the spec rule: self-report outranks indirect camera/voice estimates. */
public enum Modality {
    SELF_REPORT(0.50), TEXT(0.20), BEHAVIOR(0.15), FACE(0.10), VOICE(0.05);
    private final double weight;
    Modality(double weight) { this.weight = weight; }
    public double weight() { return weight; }
}
