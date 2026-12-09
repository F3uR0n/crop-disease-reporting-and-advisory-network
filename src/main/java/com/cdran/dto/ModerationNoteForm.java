package com.cdran.dto;

import jakarta.validation.constraints.Size;

/** Optional admin note attached to a moderation decision (Feature 20). Stored in the audit log. */
public class ModerationNoteForm {

    @Size(max = 300, message = "{moderation.validation.note.size}")
    private String note;

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
