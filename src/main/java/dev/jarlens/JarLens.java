package dev.jarlens;

import dev.jarlens.analyze.JarAnalyzer;
import dev.jarlens.model.AnalysisReport;
import dev.jarlens.report.HtmlReport;
import dev.jarlens.report.JsonReport;
import dev.jarlens.report.TextReport;
import dev.jarlens.util.Format;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** JarLens command-line interface. Zero dependencies — pure JDK. */
public final class JarLens {

    public static final String VERSION = "1.0.0";

    public static void main(String[] args) {
        Config cfg;
        try {
            cfg = parseArgs(args);
        } catch (UsageException e) {
            System.err.println("jarlens: " + e.getMessage());
            System.err.println("Run 'jarlens --help' for usage.");
            System.exit(1);
            return;
        }
        if (cfg.showHelp) {
            printHelp();
            return;
        }
        if (cfg.showVersion) {
            System.out.println("jarlens " + VERSION);
            return;
        }
        try {
            AnalysisReport report = new JarAnalyzer().analyze(cfg.input);
            writeReports(report, cfg);
            if (!cfg.quiet) {
                System.out.println(new TextReport(report, cfg.top).render());
            }
        } catch (IOException e) {
            System.err.println("jarlens: error: " + e.getMessage());
            System.exit(2);
        }
    }

    static final class Config {
        Path input;
        Path outputDir = Paths.get(".");
        List<String> formats = List.of("html");
        int top = 15;
        boolean quiet = false;
        boolean showHelp = false;
        boolean showVersion = false;
    }

    static final class UsageException extends Exception {
        UsageException(String message) {
            super(message);
        }
    }

    static Config parseArgs(String[] args) throws UsageException {
        Config cfg = new Config();
        List<String> positionals = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            switch (a) {
                case "-h", "--help" -> cfg.showHelp = true;
                case "-V", "--version" -> cfg.showVersion = true;
                case "-q", "--quiet" -> cfg.quiet = true;
                case "-o", "--output-dir" -> {
                    if (++i >= args.length) {
                        throw new UsageException("missing value for " + a);
                    }
                    cfg.outputDir = Paths.get(args[i]);
                }
                case "-f", "--format" -> {
                    if (++i >= args.length) {
                        throw new UsageException("missing value for " + a);
                    }
                    cfg.formats = parseFormats(args[i]);
                }
                case "--top" -> {
                    if (++i >= args.length) {
                        throw new UsageException("missing value for --top");
                    }
                    try {
                        cfg.top = Integer.parseInt(args[i]);
                    } catch (NumberFormatException e) {
                        throw new UsageException("invalid --top value: " + args[i]);
                    }
                    if (cfg.top < 1) {
                        throw new UsageException("--top must be at least 1");
                    }
                }
                default -> {
                    if (a.startsWith("-")) {
                        throw new UsageException("unknown option: " + a);
                    }
                    positionals.add(a);
                }
            }
        }
        if (cfg.showHelp || cfg.showVersion) {
            return cfg;
        }
        if (positionals.size() != 1) {
            throw new UsageException("expected exactly one input file, got " + positionals.size());
        }
        cfg.input = Paths.get(positionals.get(0));
        return cfg;
    }

    private static List<String> parseFormats(String value) throws UsageException {
        List<String> out = new ArrayList<>();
        for (String part : value.split(",")) {
            String f = part.trim().toLowerCase();
            switch (f) {
                case "html", "json", "text" -> out.add(f);
                case "all" -> {
                    out.add("html");
                    out.add("json");
                    out.add("text");
                }
                default -> throw new UsageException("unknown format: " + part.trim()
                        + " (expected html, json, text or all)");
            }
        }
        if (out.isEmpty()) {
            throw new UsageException("no formats given");
        }
        return List.copyOf(out);
    }

    private static void writeReports(AnalysisReport report, Config cfg) throws IOException {
        Files.createDirectories(cfg.outputDir);
        String base = stripExtension(cfg.input.getFileName().toString()) + "-lens-report";
        for (String format : cfg.formats) {
            String ext = switch (format) {
                case "json" -> "json";
                case "text" -> "txt";
                default -> "html";
            };
            Path out = cfg.outputDir.resolve(base + "." + ext);
            String content = switch (format) {
                case "json" -> JsonReport.render(report);
                case "text" -> new TextReport(report, cfg.top).render();
                default -> HtmlReport.render(report);
            };
            Files.writeString(out, content);
            if (!cfg.quiet) {
                System.out.println("Wrote " + out + " (" + Format.bytes(Files.size(out)) + ")");
            }
        }
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static void printHelp() {
        System.out.println("""
                jarlens %s — see where your jar's megabytes go.

                Usage: jarlens <file.jar|file.war|file.ear> [options]

                Analyzes a Java archive and reports:
                  - size breakdown by package (classes + resources)
                  - nested jars/wars bundled inside
                  - duplicate classes across nested jars (byte-identical or conflicting)

                Options:
                  -o, --output-dir <dir>   where to write reports (default: current directory)
                  -f, --format <fmt>       html, json, text, or all (comma-separated, default: html)
                  --top <n>                rows shown in the text report (default: 15)
                  -q, --quiet              only write report files, no console summary
                  -h, --help               show this help
                  -V, --version            show version

                Examples:
                  jarlens app.jar
                  jarlens app.jar -f all -o ./reports
                  jarlens service.war --format json --top 25
                """.formatted(VERSION));
    }
}
