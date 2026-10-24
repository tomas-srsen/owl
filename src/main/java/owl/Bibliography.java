/*
 * Copyright (C) 2016 - 2021  (See AUTHORS)
 *
 * This file is part of Owl.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package owl;

import com.google.auto.value.AutoValue;
import com.google.common.base.Preconditions;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.annotation.Nullable;

/**
 * Central catalogue of the publications cited by this library.
 *
 * <p>Each entry is a pair of constants: a citation key such as {@code CAV_16_CITEKEY} holding the
 * short string used in the literature, and a {@link Publication} {@code CAV_16} holding the
 * bibliographic details. Javadoc elsewhere in the library refers to a paper by combining both, e.g.
 * {@value owl.Bibliography#CAV_16_CITEKEY} ({@link owl.Bibliography#CAV_16}).
 *
 * <p>Every {@code Publication} declared here is collected into {@link #INDEX} at class
 * initialization time by reflection over the declared fields, so adding a paper only requires
 * adding the two constants.
 */
public class Bibliography {

  // Authors (sorted alphabetically)

  private static final String ABU_RADI = "Bader|Abu Radi";
  private static final String BOKER = "Udi Boker";
  private static final String CASARES = "Antonio Casares";
  private static final String COLCOMBET = "Thomas Colcombet";
  private static final String COURCOUBETIS = "Costas Courcoubetis";
  private static final String DURET_LUTZ = "Alexandre Duret-Lutz";
  private static final String ESPARZA = "Javier Esparza";
  private static final String FIJALKOW = "Nathanaël Fijalkow";
  private static final String JAAX = "Stefan Jaax";
  private static final String KRETINSKY = "Jan Křetínský";
  private static final String KUPFERMAN = "Orna Kupferman";
  private static final String LODING = "Christof Löding";
  private static final String LUTTENBERGER = "Michael Luttenberger";
  private static final String MEGGENDORFER = "Tobias Meggendorfer";
  private static final String MEYER = "Klara J. Meyer";
  private static final String MULLER = "David Müller";
  private static final String PIROGOV = "Anton Pirogov";
  private static final String RASKIN = "Jean-François Raskin";
  private static final String RENKIN = "Florian Renkin";
  private static final String SICKERT = "Salomon Sickert";
  private static final String STEINITZ = "Avital Steinitz";
  private static final String WALDMANN = "Clara Waldmann";
  private static final String WEININGER = "Maximilian Weininger";
  private static final String YANNAKAKIS = "Mihalis Yannakakis";
  private static final String ZIEGLER = "Christopher Ziegler";

  // Venues (sorted alphabetically)

  private static final String ATVA = "ATVA";
  private static final String CAV = "CAV";
  private static final String FMSD = "Formal Methods in System Design";
  private static final String FSTTCS = "FSTTCS";
  private static final String GANDALF = "GandALF";
  private static final String ICALP = "ICALP";
  private static final String JACM = "Journal of the ACM";
  private static final String LICS = "LICS";
  private static final String TACAS = "TACAS";
  private static final String TUM = "TUM";

  private static final String UNDER_SUBMISSION = "Under Submission";

  // Publications (sorted chronologically)

  /**
   * The citation key of {@link #JACM_95}.
   */
  public static final String JACM_95_CITEKEY = "CY95";

  /**
   * "The Complexity of Probabilistic Verification" ({@value #JACM_95_CITEKEY}, Journal of the ACM
   * 1995).
   */
  public static final Publication JACM_95 = Publication.of(
    List.of(COURCOUBETIS, YANNAKAKIS),
    "The Complexity of Probabilistic Verification",
    JACM,
    1995,
    "10.1145/210332.210339",
    "DBLP:journals/jacm/CourcoubetisY95"
  );

  /**
   * The citation key of {@link #FSTTCS_10}.
   */
  public static final String FSTTCS_10_CITEKEY = "BKS10";

  /**
   * "Parityizing Rabin and Streett" ({@value #FSTTCS_10_CITEKEY}, FSTTCS 2010).
   */
  public static final Publication FSTTCS_10 = Publication.of(
    List.of(BOKER, KUPFERMAN, STEINITZ),
    "Parityizing Rabin and Streett",
    FSTTCS,
    2010,
    "10.4230/LIPIcs.FSTTCS.2010.412",
    "DBLP:conf/fsttcs/BokerKS10"
  );

  /**
   * The citation key of {@link #CAV_16}.
   */
  public static final String CAV_16_CITEKEY = "SEJK16";

  /**
   * "Limit-Deterministic Büchi Automata for Linear Temporal Logic" ({@value #CAV_16_CITEKEY}, CAV
   * 2016).
   */
  public static final Publication CAV_16 = Publication.of(
    List.of(SICKERT, ESPARZA, JAAX, KRETINSKY),
    "Limit-Deterministic Büchi Automata for Linear Temporal Logic",
    CAV,
    2016,
    "10.1007/978-3-319-41540-6_17",
    "DBLP:conf/cav/SickertEJK16"
  );

  /**
   * The citation key of {@link #FMSD_16}.
   */
  public static final String FMSD_16_CITEKEY = "EKS16";

  /**
   * "From LTL to deterministic automata - A safraless compositional approach" ({@value
   * #FMSD_16_CITEKEY}, Formal Methods in System Design 2016).
   */
  public static final Publication FMSD_16 = Publication.of(
    List.of(ESPARZA, KRETINSKY, SICKERT),
    "From LTL to deterministic automata - A safraless compositional approach",
    FMSD,
    2016,
    "10.1007/s10703-016-0259-2",
    "DBLP:journals/fmsd/EsparzaKS16"
  );

  /**
   * The citation key of {@link #GANDALF_17}.
   */
  public static final String GANDALF_17_CITEKEY = "MS17";

  /**
   * "LTL to Deterministic Emerson-Lei Automata" ({@value #GANDALF_17_CITEKEY}, GandALF 2017).
   */
  public static final Publication GANDALF_17 = Publication.of(
    List.of(MULLER, SICKERT),
    "LTL to Deterministic Emerson-Lei Automata",
    GANDALF,
    2017,
    "10.4204/EPTCS.256.13",
    "DBLP:journals/corr/abs-1709-02102"
  );

  /**
   * The citation key of {@link #TACAS_17_1}.
   */
  public static final String TACAS_17_1_CITEKEY = "EKRS17";

  /**
   * "From LTL and Limit-Deterministic Büchi Automata to Deterministic Parity Automata" ({@value
   * #TACAS_17_1_CITEKEY}, TACAS 2017).
   */
  public static final Publication TACAS_17_1 = Publication.of(
    List.of(ESPARZA, KRETINSKY, RASKIN, SICKERT),
    "From LTL and Limit-Deterministic Büchi Automata to Deterministic Parity Automata",
    TACAS,
    2017,
    "10.1007/978-3-662-54577-5_25",
    "DBLP:conf/tacas/EsparzaKRS17"
  );

  /**
   * The citation key of {@link #TACAS_17_2}.
   */
  public static final String TACAS_17_2_CITEKEY = "KMWW17";

  /**
   * "Index Appearance Record for Transforming Rabin Automata into Parity Automata" ({@value
   * #TACAS_17_2_CITEKEY}, TACAS 2017).
   */
  public static final Publication TACAS_17_2 = Publication.of(
    List.of(KRETINSKY, MEGGENDORFER, WALDMANN, WEININGER),
    "Index Appearance Record for Transforming Rabin Automata into Parity Automata",
    TACAS,
    2017,
    "10.1007/978-3-662-54577-5_26",
    "DBLP:conf/tacas/KretinskyMWW17"
  );

  /**
   * The citation key of {@link #ATVA_18}.
   */
  public static final String ATVA_18_CITEKEY = "KMS18";

  /**
   * "Owl: A Library for ω-Words, Automata, and LTL" ({@value #ATVA_18_CITEKEY}, ATVA 2018).
   */
  public static final Publication ATVA_18 = Publication.of(
    List.of(KRETINSKY, MEGGENDORFER, SICKERT),
    "Owl: A Library for ω-Words, Automata, and LTL",
    ATVA,
    2018,
    "10.1007/978-3-030-01090-4_34",
    "DBLP:conf/atva/KretinskyMS18"
  );

  /**
   * The citation key of {@link #CAV_18}.
   */
  public static final String CAV_18_CITEKEY = "KMSZ18";

  /**
   * "Rabinizer 4: From LTL to Your Favourite Deterministic Automaton" ({@value #CAV_18_CITEKEY},
   * CAV 2018).
   */
  public static final Publication CAV_18 = Publication.of(
    List.of(KRETINSKY, MEGGENDORFER, SICKERT, ZIEGLER),
    "Rabinizer 4: From LTL to Your Favourite Deterministic Automaton",
    CAV,
    2018,
    "10.1007/978-3-319-96145-3_30",
    "DBLP:conf/cav/KretinskyMSZ18"
  );

  /**
   * The citation key of {@link #LICS_18}.
   */
  public static final String LICS_18_CITEKEY = "EKS18";

  /**
   * "One Theorem to Rule Them All: A Unified Translation of LTL into ω-Automata" ({@value
   * #LICS_18_CITEKEY}, LICS 2018).
   */
  public static final Publication LICS_18 = Publication.of(
    List.of(ESPARZA, KRETINSKY, SICKERT),
    "One Theorem to Rule Them All: A Unified Translation of LTL into ω-Automata",
    LICS,
    2018,
    "10.1145/3209108.3209161",
    "DBLP:conf/lics/EsparzaKS18"
  );

  /**
   * The citation key of {@link #ATVA_19}.
   */
  public static final String ATVA_19_CITEKEY = "LP19a";

  /**
   * "New Optimizations and Heuristics for Determinization of Büchi" ({@value #ATVA_19_CITEKEY},
   * ATVA 2019).
   */
  public static final Publication ATVA_19 = Publication.of(
    List.of(LODING, PIROGOV),
    "New Optimizations and Heuristics for Determinization of Büchi",
    ATVA,
    2019,
    "10.1007/978-3-030-31784-3_18",
    "DBLP:conf/atva/LodingP19"
  );

  /**
   * The citation key of {@link #DISSERTATION_19}.
   */
  public static final String DISSERTATION_19_CITEKEY = "S19";

  /**
   * "A Unified Translation of Linear Temporal Logic to ω-Automata" ({@value
   * #DISSERTATION_19_CITEKEY}, TUM 2019).
   */
  public static final Publication DISSERTATION_19 = Publication.of(
    List.of(SICKERT),
    "A Unified Translation of Linear Temporal Logic to ω-Automata",
    TUM,
    2019,
    null,
    "DBLP:phd/dnb/Sickert19"
  );

  /**
   * The citation key of {@link #ICALP_19_1}.
   */
  public static final String ICALP_19_1_CITEKEY = "LP19b";

  /**
   * "Determinization of Büchi Automata: Unifying the Approaches of Safra and Muller-Schupp"
   * ({@value #ICALP_19_1_CITEKEY}, ICALP 2019).
   */
  public static final Publication ICALP_19_1 = Publication.of(
    List.of(LODING, PIROGOV),
    "Determinization of Büchi Automata: Unifying the Approaches of Safra and Muller-Schupp",
    ICALP,
    2019,
    "10.4230/LIPIcs.ICALP.2019.120",
    "DBLP:conf/icalp/LodingP19"
  );

  /**
   * The citation key of {@link #ICALP_19_2}.
   */
  public static final String ICALP_19_2_CITEKEY = "AK19";

  /**
   * "Minimizing GFG Transition-Based Automata" ({@value #ICALP_19_2_CITEKEY}, ICALP 2019).
   */
  public static final Publication ICALP_19_2 = Publication.of(
    List.of(ABU_RADI, KUPFERMAN),
    "Minimizing GFG Transition-Based Automata",
    ICALP,
    2019,
    "10.4230/LIPIcs.ICALP.2019.100",
    "DBLP:conf/icalp/RadiK19"
  );

  /**
   * The citation key of {@link #LICS_20}.
   */
  public static final String LICS_20_CITEKEY = "SE20";

  /**
   * "An Efficient Normalisation Procedure for Linear Temporal Logic and Very Weak Alternating
   * Automata" ({@value #LICS_20_CITEKEY}, LICS 2020).
   */
  public static final Publication LICS_20 = Publication.of(
    List.of(SICKERT, ESPARZA),
    "An Efficient Normalisation Procedure for Linear Temporal Logic and Very Weak Alternating "
      + "Automata",
    LICS,
    2020,
    "10.1145/3373718.3394743",
    "DBLP:conf/lics/SickertE20"
  );

  /**
   * The citation key of {@link #JACM_20}.
   */
  public static final String JACM_20_CITEKEY = "EKS20";

  /**
   * "A Unified Translation of Linear Temporal Logic to ω-Automata" ({@value #JACM_20_CITEKEY},
   * Journal of the ACM 2020).
   */
  public static final Publication JACM_20 = Publication.of(
    List.of(ESPARZA, KRETINSKY, SICKERT),
    "A Unified Translation of Linear Temporal Logic to ω-Automata",
    JACM,
    2020,
    "10.1145/3417995",
    "DBLP:journals/jacm/EsparzaKS20"
  );

  /**
   * The citation key of {@link #ICALP_21}.
   */
  public static final String ICALP_21_CITEKEY = "CCF21";

  /**
   * "Optimal Transformations of Games and Automata Using Muller Conditions" ({@value
   * #ICALP_21_CITEKEY}, ICALP 2021).
   */
  public static final Publication ICALP_21 = Publication.of(
    List.of(CASARES, COLCOMBET, FIJALKOW),
    "Optimal Transformations of Games and Automata Using Muller Conditions",
    ICALP,
    2021,
    "10.4230/LIPIcs.ICALP.2021.123",
    "DBLP:conf/icalp/CasaresCF21"
  );

  /**
   * The citation key of {@link #UNDER_SUBMISSION_21}.
   */
  public static final String UNDER_SUBMISSION_21_CITEKEY = "SLM21";

  /**
   * "(title not known yet)" ({@value #UNDER_SUBMISSION_21_CITEKEY}, Under Submission 2021).
   */
  public static final Publication UNDER_SUBMISSION_21 = Publication.of(
    List.of(SICKERT, LUTTENBERGER, MEYER),
    "(title not known yet)",
    UNDER_SUBMISSION,
    2021,
    null,
    null
  );

  /**
   * The citation key of {@link #UNDER_SUBMISSION_22}.
   */
  public static final String UNDER_SUBMISSION_22_CITEKEY = "CDMRS22";

  /**
   * "Practical Applications of the Alternating Cycle Decomposition" ({@value
   * #UNDER_SUBMISSION_22_CITEKEY}, Under Submission 2022).
   */
  public static final Publication UNDER_SUBMISSION_22 = Publication.of(
    List.of(CASARES, DURET_LUTZ, MEYER, RENKIN, SICKERT),
    "Practical Applications of the Alternating Cycle Decomposition",
    UNDER_SUBMISSION,
    2022,
    null,
    null
  );

  // This field is initialised with values obtained through reflection.
  /**
   * Maps every citation key occurring in this class to its publication.
   *
   * <p>Keys that would be ambiguous are disambiguated by appending a lower-case letter, e.g.,
   * {@code LP19a} and {@code LP19b} for two papers by the same authors in the same year.
   */
  public static final Map<String, Publication> INDEX;

  static {
    Map<String, List<Publication>> index = new HashMap<>();
    Map<Publication, String> predefinedCiteKeys = new HashMap<>();

    try {
      Field[] declaredFields = Bibliography.class.getDeclaredFields();

      for (Field field : declaredFields) {
        if (Modifier.isStatic(field.getModifiers())) {
          Object object = field.get(null);

          if (object instanceof Publication publication) {
            var predefinedCiteKey = Bibliography.class.getField(field.getName() + "_CITEKEY");

            index.merge(publication.citeKey(), List.of(publication), (x, y) -> {
              var xCopy = new ArrayList<>(x);
              xCopy.addAll(y);
              return xCopy;
            });

            predefinedCiteKeys.put(publication, (String) predefinedCiteKey.get(null));
          }
        }
      }
    } catch (IllegalAccessException | NoSuchFieldException e) {
      throw new ExceptionInInitializerError(e);
    }

    Map<String, Publication> disambiguatedIndex = new HashMap<>();

    index.forEach((key, publications) -> {
      if (publications.size() == 1) {
        disambiguatedIndex.put(key, publications.get(0));
        return;
      }

      publications.sort(Comparator.comparing(Publication::venue));

      char suffix = 'a';

      for (Publication publication : publications) {
        var oldValue = disambiguatedIndex.put(key + suffix, publication);
        assert oldValue == null;
        suffix++;
      }
    });

    disambiguatedIndex.forEach((key, publication) -> {
      assert key.equals(predefinedCiteKeys.get(publication));
    });

    INDEX = Map.copyOf(disambiguatedIndex);
  }

  private Bibliography() {}

  /**
   * A publication referenced from the documentation or from the implementation of an algorithm.
   *
   * <p>Instances are immutable and are only created from within {@link Bibliography}, which keeps
   * the catalogue consistent with the citation keys it exposes.
   */
  @AutoValue
  public abstract static class Publication {

    /**
     * Returns the authors, in the order in which they appear on the paper.
     */
    public abstract List<String> authors();

    /**
     * Returns the title of the publication.
     */
    public abstract String title();

    /**
     * Returns the venue the publication was published in, or a placeholder for a report or a
     * preprint.
     */
    public abstract String venue();

    /**
     * Returns the year of publication.
     */
    public abstract int year();

    /**
     * Returns the DOI of the publication if it has one.
     */
    public abstract Optional<String> doi();

    /**
     * Returns the DBLP key of the publication if it is indexed there.
     */
    public abstract Optional<String> dblpKey();

    private static Publication of(List<String> authors, String title, String venue, int year,
      @Nullable String doi, @Nullable String dblpKey) {

      Preconditions.checkArgument(dblpKey == null || dblpKey.startsWith("DBLP:"));

      return new AutoValue_Bibliography_Publication(
        List.copyOf(authors),
        title,
        venue,
        year,
        Optional.ofNullable(doi),
        Optional.ofNullable(dblpKey));
    }

    /**
     * Returns the authors, the title, the venue and the year of this publication, followed by the
     * link to its DOI and to its BibTeX entry on DBLP when they are known.
     *
     * @return a textual description of this publication spanning up to four lines
     */
    @Override
    @SuppressWarnings("PMD.UseStringBufferForStringAppends")
    public final String toString() {
      var publication = String.format("%s:\n\"%s\". %s %s\n",
        String.join(", ", authors()).replace('|', ' '),
        title(),
        venue(),
        year()
      );

      if (doi().isPresent()) {
        publication += String.format("DOI: https://doi.org/%s\n", doi().get());
      }

      if (dblpKey().isPresent()) {
        publication += String.format(
          "BibTeX: https://dblp.uni-trier.de/rec/bibtex/%s\n",
          dblpKey().get().substring(5));
      }

      return publication;
    }

    private String citeKey() {
      return authors().stream()
        .map(x -> String.valueOf(
          x.charAt(x.contains("|") ? x.indexOf('|') + 1 : x.lastIndexOf(' ') + 1)))
        .collect(Collectors.joining())
        + Integer.toString(year()).substring(2);
    }
  }
}
