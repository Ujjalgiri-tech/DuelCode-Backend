package DuelCode_Backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A public example attached to a problem. Examples are shown to users; they are
 * separate from evaluation test cases. Hidden test data lives in {@link TestCase}.
 */
@Entity
@Table(name = "examples", indexes = {
    @Index(name = "idx_examples_problem_id", columnList = "problem_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Example {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @Column(name = "ordinal", nullable = false)
    @Builder.Default
    private Integer ordinal = 0;

    /** Optional short label for the example. */
    @Column(length = 200)
    private String title;

    /** Sample input text. */
    @Column(columnDefinition = "TEXT")
    private String input;

    /** Sample output text. */
    @Column(columnDefinition = "TEXT")
    private String output;

    /** Optional explanation. */
    @Column(columnDefinition = "TEXT")
    private String explanation;
}
