package com.thapar.tasks.util;

import com.thapar.tasks.model.Task;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Writes a list of tasks to a .csv file (character stream) that opens in Excel. */
public final class CsvExporter {

    private CsvExporter() { }

    public static void exportTasks(List<Task> tasks, File file) throws IOException {
        try (BufferedWriter out = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            out.write('﻿');   // tells Excel the file is UTF-8 (so ₹ shows correctly)
            out.write("Title,Category,Pay,Deadline,Status,Assigned To,Applicants");
            out.newLine();
            for (Task t : tasks) {
                out.write(cell(t.getTitle()) + ","
                        + cell(t.getCategory()) + ","
                        + cell(t.getPay()) + ","
                        + t.getDeadline() + ","
                        + t.getStatus() + ","
                        + cell(t.getAssignedText()) + ","
                        + t.getApplicantCount());
                out.newLine();
            }
        }
    }

    // Wrap in quotes so commas inside a title don't break the columns
    private static String cell(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
