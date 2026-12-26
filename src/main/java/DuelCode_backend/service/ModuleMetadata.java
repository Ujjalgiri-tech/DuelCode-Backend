package DuelCode_backend.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Original DuelCode presentation metadata for the existing database modules.
 * Module names in the database are never renamed; display names are mapped
 * only for presentation (for example "Linked Lists" -> "Linked List").
 */
public final class ModuleMetadata {

    public record Meta(String displayName, String description, String icon, String tone) {}

    private static final Map<String, Meta> BY_DB_NAME = new LinkedHashMap<>();
    private static final List<String> DISPLAY_ORDER = List.of(
        "Arrays", "Queue", "Linked Lists", "Binary Trees", "Strings", "Hashing",
        "Database", "Mind Games", "Stack", "Searching", "Sorting", "Graphs",
        "Recursion", "Dynamic Programming"
    );

    static {
        BY_DB_NAME.put("Arrays", new Meta("Arrays",
            "Store, scan and transform ordered collections with indexing and prefix patterns.", "layers", "indigo"));
        BY_DB_NAME.put("Queue", new Meta("Queue",
            "Model first-in, first-out processing with deques and breadth-first queues.", "listOrdered", "sky"));
        BY_DB_NAME.put("Linked Lists", new Meta("Linked List",
            "Connect nodes and practice pointer updates with linear traversal.", "link", "violet"));
        BY_DB_NAME.put("Binary Trees", new Meta("Trees",
            "Traverse, inspect and build rooted trees with recursive and iterative methods.", "gitBranch", "emerald"));
        BY_DB_NAME.put("Strings", new Meta("Strings",
            "Work with characters, substrings, palindromes and pattern operations.", "type", "cyan"));
        BY_DB_NAME.put("Hashing", new Meta("Hash Table",
            "Use maps and sets for constant-time lookups, counting and grouping.", "hash", "pink"));
        BY_DB_NAME.put("Database", new Meta("Database",
            "Practice querying, filtering and organizing relational data.", "database", "blue"));
        BY_DB_NAME.put("Mind Games", new Meta("Mind Games",
            "Sharpen logic and pattern reasoning with short brain-teasing challenges.", "brain", "rose"));
        BY_DB_NAME.put("Stack", new Meta("Stack",
            "Use last-in, first-out order for nesting, undo and monotonic problems.", "blocks", "amber"));
        BY_DB_NAME.put("Searching", new Meta("Searching",
            "Find values and boundaries with linear scans and binary search.", "search", "teal"));
        BY_DB_NAME.put("Sorting", new Meta("Sorting",
            "Order data with comparison sorts and custom ordering logic.", "arrowUpDown", "orange"));
        BY_DB_NAME.put("Graphs", new Meta("Graphs",
            "Explore connections with BFS, DFS and shortest-path ideas.", "share2", "blue"));
        BY_DB_NAME.put("Recursion", new Meta("Recursion",
            "Break problems into smaller calls and control the call stack.", "repeat", "fuchsia"));
        BY_DB_NAME.put("Dynamic Programming", new Meta("Dynamic Programming",
            "Reuse solved subproblems with memoization and tabulation.", "grid2x2", "purple"));
        BY_DB_NAME.put("Greedy Algorithms", new Meta("Greedy Algorithms",
            "Make locally best choices that hold up globally.", "target", "yellow"));
        BY_DB_NAME.put("Two Pointers", new Meta("Two Pointers",
            "Move two indexes together to reduce nested scanning.", "moveHorizontal", "lime"));
        BY_DB_NAME.put("Sliding Window", new Meta("Sliding Window",
            "Track a moving range to solve subarray and substring tasks.", "panelRight", "indigo"));
    }

    private ModuleMetadata() {}

    public static Meta forModule(String dbName, String dbDescription) {
        Meta meta = dbName == null ? null : BY_DB_NAME.get(dbName);
        String name = dbName == null || dbName.isBlank() ? "Module" : dbName;
        String description = dbDescription != null && !dbDescription.isBlank()
            ? dbDescription
            : meta != null ? meta.description()
            : "Practice " + name + " with adaptive challenges from the DuelCode question bank.";
        if (meta == null) {
            return new Meta(name, description, "code", "slate");
        }
        return new Meta(meta.displayName(), description, meta.icon(), meta.tone());
    }

    public static int orderIndex(String dbName) {
        int i = DISPLAY_ORDER.indexOf(dbName);
        return i >= 0 ? i : 1000;
    }
}
