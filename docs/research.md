# What the research says about Limiar

An item-by-item review of the concept, done in December 2026. Scientific papers were consulted through PubMed (abstracts and, where noted, full text). Sources on tradition were read on the web.

**Conclusion.** The approach has support for lucid dreaming, but the core of the tool is not the 18-minute video. It is the work done in the middle of the night, together with dream recall and the sound cue. The 18 minutes serve as training and relaxation. For "leaving the body" there are reports and brain-based explanations, but no method with demonstrated efficacy. Nothing guarantees a result.

## Comparison with the app

This table refers mostly to the visual web version (`index.html`).

| Part | What the sources say | Evidence | What was done |
|---|---|---|---|
| 400, 600 and 800 Hz cue, 650 ms | One of the sounds in the smartphone study [1] | Good, one group of studies | Kept |
| Voice paired with the cue | In the study, the sound was linked to a state: observing thought, body, breathing and what differs from waking life [1] | Good | Instruction rewritten |
| Cue while falling asleep | 12 plays without instructions, over 15 min [1] | Good | Added to the sleep cue |
| Cue after 6 h | The study plays every 20 to 40 s with rising volume. The app played every 8 min, and few plays would land in REM sleep [1] | Good | New optional "as in the study" pace |
| Wake back to bed after 5 h | 6 h gave 36% to 54% [2]. After 4 h 30, 0% to 26% [3]. At home, after 5 h, about 16.5% of nights [4] | Moderate, small groups | Default is now 6 h; 5 h is still available |
| 5 min awake | The laboratory used 30 to 60 min [2]. At home, the average was 9 min [4] | Moderate | Options of 5, 10 and 30 min; 10 is the default, close to the home average |
| What to do while awake | Write the dream down, find the dream sign, practice the phrase [2] | Moderate | Redone in that order, with a writing field |
| Intention phrase | The tested phrase is "next time I am dreaming..." [2, 4] | Moderate | The app replaced it with a free intention. Fixed |
| Cycling through the senses (SSILD) | Performs like MILD, but in the middle of the night. Combining both did not help [4] | Moderate | Became a wake-back-to-bed option. At bedtime it only teaches the method |
| Impossible scenes | Virtual reality training with dream-like scenes increased lucidity [5, 6] | Indirect: it was virtual reality | Kept |
| Ascent | Flying in virtual reality increased flying dreams [7]. Ordinary video shows up in 3% to 43% of dreams [8] | Indirect | Kept |
| Outside perspective | Sensations of movement usually come before the image of the body [9]. Hypnotic suggestion changed the perceived location of the body [10] | Indirect | Movement before image |
| Tattva | Golden Dawn: stare for about 20 s, see the opposite color, enlarge it and step through it like a door [A] | Tradition | The door now has the opposite color |
| Red lotus at the throat | Tibetan dream yoga [B] | Tradition | Kept |
| Binaural beats | Medium effect on anxiety and attention, with mixed results [11, 12]. Nothing found on projection | Uncertain | Warning kept |
| Journal | Recalling more dreams goes along with more lucidity [4] | Good, but it is an association | The home screen asks for recall first |
| Card test | Similar tests have been done, without repeatable proof (below) | – | Kept, with 25% chance level |

### Limits of the smartphone study

The main result was favorable: the trained sound beat the two controls combined. Compared only with the nights without sound, there was no difference. The gain also disappeared when people who hardly recalled dreams were included, and the sound disturbed sleep more. That is why the intense pace is not the default.

### Limits of the timing comparison

The figures for 6 h and 4 h 30 come from separate studies that changed more than one thing at once. They suggest that 6 h is better, but do not prove it.

## Red light during REM

- **In favor.** In a 1987 study, 17 of 28 people reported a lucid dream with light during REM. In 1995, 14 people used a mask at home, with the light on during alternate nights without their knowledge. There were 22 lucid dreams with light and 10 without, and the light was seen in dreams 73 times versus 9 [25].
- **Against.** In another laboratory, light produced 1 confirmed lucid dream in 18 attempts. Vibration on the wrist or ankle produced 2 in 27 [26, excerpts only].
- **Light and sound together, with training.** In a laboratory nap, people who received the cues during REM had more confirmed lucid dreams than those who only trained, who stayed at 17% [27, excerpts only].
- **Conclusion.** No cue forces lucidity. The light enters the dream, and training before sleep teaches what it means. A review of masks and headbands concluded that better studies are needed [25].
- **Safety.** The consensus on light-triggered seizures treats 3 or more flashes per second as a risk, and also saturated red transitions [28]. The most dangerous range is 15 to 25 per second, but there are cases from 1 to 65 [29]. So the mask makes 1 wave every 2 s, dim and without sharp edges, and is contraindicated for anyone with a history of seizures.
- **What could not be found.** The full texts of the 1995 study, [26] and [27] did not open. The brightness and pace used here are a safety choice of this project, not copied from the studies.
- **Binaural beats.** Two small studies saw changes in sleep, with 10 and 20 people: falling asleep faster in one, more REM in the other, with no agreement between them [30, 31]. Neither measured lucid dreaming or projection. In the app they are optional and only used during training.

## App with watch: cues during REM

- **Basis.** Konkoly and colleagues tested a smartphone app at home [21]. Before sleep, the person links a sound to a state of attention. The sound returns after 6 hours of sleep. With 19 people, lucid dreams rose from 0.74 to 2.11 per week. A second experiment, with a blinded control, also found an effect. Many participants were already interested in the topic, and several dropped out.
- **What changed here.** The study played by the clock. The authors suggest playing only in REM as an improvement. The watch tries to do that with movement and heart rate.
- **How accurate the detector is.** Measured in 31 people with laboratory sleep recordings [22], always on people left out of the training data. By clock time alone, 37% of cues land in REM. With the detector, 60%, with 37% in light sleep, 3% awake and almost nothing in deep sleep. In 6 of the 31 people, there were less than 5 minutes of cues in REM. Numbers in `detector/resultado.txt`.
- **Limits.** The data come from an Apple Watch. On a Galaxy or Pixel Watch, accuracy is unknown. With a very noisy heart rate, it falls to 40%. Nobody has tested whether this app causes lucid dreams.
- **Stages in the morning summary.** Another model separates awake, light, deep and REM using the whole night. On people left out of training, it gets 68% of epochs right (kappa 0.43). It finds 64 of 106 awakenings of 2 minutes or more; of the 86 it reports, 78 are real. The median error in total REM is 24 minutes. Numbers in `detector/fases_resultado.txt`.
- **Samsung Health.** The app can read the stages it recorded and compare. Both measurements are estimates.
- **Voice when waking from a dream.** Optional and experimental. No test of this use with a watch was found.
- **Wake back to bed.** In the laboratory, with 6 hours of prior sleep, 36% to 54% had a lucid dream [2]. With 4 h 30, this fell to 26% or less, and waking people by the clock, without waiting for REM, gave no case in 20 [3]. So the app waits for a likely REM period to end, between 5 h 30 and 6 h 45 of sleep. In 24 laboratory nights, on people left out of detector training, this landed right after REM in 13; with a fixed time of 5 h 30, in 7. There is never a second interruption in the same night, and the limit is 2 per week.
- **Time awake.** Starts at 10 minutes. The laboratory used 30 to 60 [2]; at home, the average was 9 [4]. Falling back asleep within 10 minutes predicted success [4], so the app shortens training for people who take long to fall asleep.
- **Nap.** The detector was trained on full nights. On 90-minute stretches from the end of the night, starting from zero, it hardly ever pointed to REM. With its internal clock advanced to 6 h, 64% to 67% of the chosen minutes were REM. These are stretches of nights, not real naps: accuracy in naps is unknown. Numbers in `detector/sessoes_resultado.txt`.
- **Automatic adjustment.** Fixed, visible rules (`Refino.kt`), not machine learning. It changes at most one setting at a time, besides the volume. With few nights, improvement may be chance.
- **Personal test.** The app draws each night, in blocks of 4, and compares lucid dreams per night between two sides. For the sound question, the side stays hidden until the end, like the blinded control in the study [21]. The calculation uses Poisson with a Gamma(0.5; 3) prior. A "hint" requires a 95% chance that one side is better; "strong", 99%, always with 8 or more nights on each side. Only reported nights count.
- **How much the test can see.** Simulation in `detector/poder.py`, with a reading every 2 nights. If the effect is the one in the study (0.74 versus 2.11 per week), a strong result appears in 15% of tests with 14 nights per side, 39% with 30 and 67% with 60. With a larger effect (0.74 versus 4), in 54%, 89% and 100%. If the sides are equal, a wrong strong result appears in 8% to 11% of tests.
- **Before and after.** The comparison with mornings without the app is not randomized. Expectation and the habit of writing dreams down can also raise the count.
- **Personal detector threshold.** With 5 Samsung Health nights, the app picks the cutoff that best matches its REM, with at least 30 minutes of cues per night. The reference is also an estimate, and the gain shown is optimistic, because it uses the same nights used to choose.
- **REM pattern of each person.** Measured in 68 people with two consecutive nights at home, with electrodes [24]. The time of the first REM repeats moderately (correlation 0.48), with a median difference of 24 minutes between nights. Predicting from the person's other night barely beat the average pattern (median error 23 versus 22 minutes; mean error 39 versus 43). So the forecast is information only and does not decide when the sound plays. The app shows its own error, night by night. Numbers in `detector/pessoal_resultado.txt`.
- **Learned threshold.** The app mixes, half and half, the common cutoff with the one taken from the person's nights. In 26 people, with almost the same sound time, the least-served quarter went from 26 to 36 minutes or less of cues in REM, and accuracy went from 65% to 66%. The cutoff came from half of the same night, not from earlier nights: the gain between nights still has to be seen. Numbers in `detector/exigencia_resultado.txt`.
- **What did not work.** Giving the detector the time since the last REM did not improve accuracy after 4 h (AUC from 0.836 to 0.823). It was left out. Numbers in `detector/ciclo_resultado.txt`.
- **Out-of-body experience.** In an online survey with 329 people, some reported inducing the exit from the body, often near sleep paralysis, with more positive emotions [23]. This is self-report, not a test of a method.
- **Deep sleep is not the target.** The most vivid dreams and lucidity concentrate in REM. That is why the app avoids deep sleep.
- **Cost.** In the study, the sounds made sleep more restless. The app stops when the person moves, limits the volume, suggests rest after 4 nights in 7 days and pauses for 14 days if things feel unreal or bad nights follow one another.
- **Volume.** Training only gets quieter. During sleep, the cue rises slowly up to a ceiling, as in the study. This is an exception to the always-decreasing volume rule of the visual version.

## Mental projection scenes

This section does not reveal the meanings, so as not to spoil the experience. They appear in the app after each report.

- **Method.** It comes from the guided imagery of Hanscarl Leuner, a psychiatrist who started from fixed scenes such as field, mountain, stream and house [H, 19]. The questions are open so as not to suggest the answer. The cave is also his. The others were chosen for this project because they are common symbols.
- **Meanings.** Each one names its author. Freud, Jung and Miller were read in the original, in the public domain. Leuner's text did not open, and what is attributed to him comes from summaries; the app says so. Miller's book is folklore.
- **Sealed answer.** Four objects, from a list of up to twelve, are drawn per visit, leaving out the ones the scene shows, and one is the right one. The SHA-256 seal proves it was chosen before the report. Chance level is 25%. The four-image format comes from ganzfeld tests, whose results are still disputed [I].
- **Carrying it into sleep.** A device that repeats a theme while the person falls asleep managed to place it in dreams [20]. Here the repetition happens only before sleep, which is weaker and untested.
- **Places with a function.** The bedroom and the clouds train the sensation of movement and flight, which has only indirect support [7, 9]. The city trains noticing impossible details and the intention phrase.
- **Personal map.** Counts words that return on different days and excludes what the app said or showed. It is counting, not interpretation.
- **Caution.** Jung warned that a similar method, active imagination, can draw a person away from reality [J]. The same screening and the same pause as in training apply.

## Astral projection and out-of-body experience

**What is known.** In eight surveys with random samples, 6% to 14% of people reported at least one [C]. Electrical stimulation of the right angular gyrus triggered the experience in one patient [13]. It also appears in sleep paralysis, linked to sensations of movement and balance [9]. A woman who said she could produce it at will showed, in MRI, activity consistent with imagined movement [14].

**Does information come from outside?** Charles Tart reported that a participant read a five-digit number that was out of reach. It was a single case. Robert Monroe tried the same and failed [C, D]. In the AWARE II study, during cardiac arrests, nobody identified the hidden image [15]. No controlled and repeated demonstration was found.

**Projectiology (Waldo Vieira).** The central exercise is the vibrational state: moving attention at will from head to toe and back, gradually faster [E, F]. The EEG recording was done with the movement's own authors. They describe it as preliminary and lacking the necessary rigor [F]. No independent confirmation was found. The app uses a slow version, as a focus of attention, without claiming that it moves energy.

**Robert Monroe.** The tapes of his institute use "mind awake, body asleep", rolling "like a log" and floating [G]. No controlled trial showing that they cause projection was found.

**Occultism.** The Golden Dawn text already included cautions: do not practice when tired or ill, start with short visits, leave days between attempts and do not trust the appearance of the visions [A].

## Risks

- Using lucidity induction techniques predicted an increase in dissociation and schizotypy symptoms over 2 months [16]. This is an association, not proof of cause. It supports the screening and the 2-week pause.
- In forum reports, problems came more from failed attempts and from dreams with little control [17]. The guide now says not to insist.
- Sleep paralysis is reported more often when lying on the back [18]. The guide now explains what it is and how to reduce it.
- Galantamine appears in studies, but it is a drug. The app does not suggest it.

## What could not be verified

- Monroe's book, the Gateway manual and Susan Blackmore's page did not open.
- Neither did Vieira's treatises. Articles by his followers were read instead.
- From the Golden Dawn, only the clairvoyance section was read, not the whole volume. It only gives the opposite color of the yellow square (lavender blue). The other four are a choice of this project.
- Google Scholar was not used directly. The search was done on PubMed and the web.
- No study has tested this app or this combination of parts.

## Sources

1. Konkoly, 2024, full text. https://doi.org/10.1016/j.concog.2024.103759
2. Erlacher and Stumbrys, 2020, full text. https://doi.org/10.3389/fpsyg.2020.01383
3. Erlacher, 2022. https://doi.org/10.3390/clockssleep4020021
4. International ILDIS study, 2020, excerpts of the full text. https://doi.org/10.3389/fpsyg.2020.01746
5. Virtual reality training, 4 weeks. https://doi.org/10.1098/rstb.2019.0697
6. Signorelli, 2026. https://doi.org/10.3389/fpsyg.2026.1924370
7. Picard-Deland, 2020. https://doi.org/10.1016/j.concog.2020.102958
8. Diushekeeva, 2024, review. https://doi.org/10.3390/brainsci14070662
9. Cheyne and Girard, 2009. https://doi.org/10.1016/j.cortex.2007.05.002
10. Hypnotic suggestion and body location. https://doi.org/10.1016/j.cortex.2017.08.025
11. Binaural beats, meta-analysis. https://doi.org/10.1007/s00426-018-1066-8
12. Binaural beats, meta-analysis. https://doi.org/10.1007/s00426-022-01706-7
13. Angular gyrus stimulation. https://doi.org/10.1038/419269a
14. Smith and Messier, 2014, one case. https://doi.org/10.3389/fnhum.2014.00070
15. Parnia, 2023 (AWARE II). https://doi.org/10.1016/j.resuscitation.2023.109903
16. Aviram and Soffer-Dudek, 2018. https://doi.org/10.3389/fpsyg.2018.00384
17. Benefits and risks reported in a forum, full text. https://doi.org/10.1093/sleepadvances/zpac027
18. Cheyne, 2002. https://doi.org/10.1046/j.1365-2869.2002.00297.x
19. Leuner, 1969, reference only. https://doi.org/10.1176/appi.psychotherapy.1969.23.1.4
20. Haar Horowitz, 2020, abstract. https://doi.org/10.1016/j.concog.2020.102938
21. Konkoly, 2024, full text (same as 1). https://doi.org/10.1016/j.concog.2024.103759
22. Walch, 2019, abstract and data. https://doi.org/10.1093/sleep/zsz180
23. Herrero, 2023, abstract. https://doi.org/10.1111/jsr.13703
24. Sleep-EDF Expanded, data. https://doi.org/10.13026/C2X676
25. Mota-Rolim, 2019, review, full text. Contains the figures from LaBerge (1987) and LaBerge and Levitan (1995). https://doi.org/10.3389/fnins.2019.00428
26. Paul, Schädlich and Erlacher, 2014, excerpts. https://journals.ub.uni-heidelberg.de/index.php/IJoDR/article/view/13044
27. Carr, Konkoly and colleagues, 2020, excerpts. https://cronfa.swan.ac.uk/Record/cronfa53997/Details
28. Harding, 2005, consensus, abstract. https://doi.org/10.1111/j.1528-1167.2005.31305.x
29. Fisher, 2005, review, abstract. https://doi.org/10.1111/j.1528-1167.2005.31405.x
30. Lee, 2024, abstract. https://doi.org/10.1093/sleep/zsae097
31. Dabiri, 2026, abstract. https://doi.org/10.1016/j.actpsy.2026.107506

Tradition and history:

- A. Regardie, *The Golden Dawn*, vol. 4. https://archive.org/stream/IsraelRegardie-TheGoldenDawn-Vol4-1940/IsraelRegardie-TheGoldenDawn-Vol4-1940_djvu.txt
- B. Tenzin Wangyal. https://www.lionsroar.com/is-this-a-dream/
- C. Psi Encyclopedia, out-of-body experience. https://psi-encyclopedia.spr.ac.uk/articles/out-body-experience-obe
- D. Psi Encyclopedia, Robert Monroe. https://psi-encyclopedia.spr.ac.uk/articles/robert-monroe
- E. Trivellato, 2020. https://autoricerca.netlify.app/pdf/AutoRicerca20_2020_Art2_Trivellato_51-87.pdf
- F. Alegretti, 2011. https://autoricerca.netlify.app/pdf/autoricercan1anno2011-alegretti-59-98.pdf
- G. Mother Earth News, 1983. https://www.motherearthnews.com/sustainable-living/nature-and-environment/altered-states-of-consciousness-zmaz83mazraw/
- H. Crampton, *Guided Imagery*, with Leuner's list of scenes. https://psychosynthesisresources.com/NieuweBestanden/Guidedimagery.pdf
- I. Wikipedia, ganzfeld experiment. https://en.wikipedia.org/wiki/Ganzfeld_experiment
- J. Wikipedia, active imagination. https://en.wikipedia.org/wiki/Active_imagination
- Miller, *Ten Thousand Dreams Interpreted*. https://www.gutenberg.org/ebooks/926
- Freud, *A General Introduction to Psychoanalysis*. https://www.gutenberg.org/ebooks/38219
- Jung, *Psychology of the Unconscious*. https://www.gutenberg.org/ebooks/65903
