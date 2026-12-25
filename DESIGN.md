---
name: promptfoo4j documentation
description: A numbered Java reference book, open beside the page.
colors:
  cover: "#025f74"
  cover-deep: "#004d61"
  cover-ink: "#ffffff"
  cover-ink-soft: "#cfe8ed"
  place: "#b84a1f"
  place-ink: "#a03d17"
  leaf: "#eaf5f7"
  leaf-strong: "#d5e9ed"
  page: "#ffffff"
  ink: "#171a26"
  ink-soft: "#4a5168"
  ink-faint: "#5c647c"
  rule: "#bcdbe1"
  scroll-shade: "#b9dae1"
  string: "#4d6212"
  number: "#7a4a00"
  meta: "#6a2f87"
typography:
  display:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "13rem"
    fontWeight: 700
    lineHeight: 0.8
  headline:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "2.75rem"
    fontWeight: 700
    lineHeight: 1.15
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "1.75rem"
    fontWeight: 700
    lineHeight: 1.25
  title-sm:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "1.3125rem"
    fontWeight: 700
    lineHeight: 1.3
  body:
    fontFamily: "Source Serif 4, Georgia, serif"
    fontSize: "1.125rem"
    fontWeight: 400
    lineHeight: 1.6
  label:
    fontFamily: "Source Sans 3, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 600
    lineHeight: 1.4
  table:
    fontFamily: "Source Sans 3, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.45
  navigation:
    fontFamily: "Source Sans 3, system-ui, sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 400
    lineHeight: 1.3
  code:
    fontFamily: "JetBrains Mono, ui-monospace, Menlo, monospace"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.65
rounded:
  none: "0"
  sm: "3px"
spacing:
  paragraph: "1.125rem"
  gutter-narrow: "1.25rem"
  block: "1.5rem"
  columns: "2.5rem"
  section: "3rem"
  gutter: "4.5rem"
components:
  cover-band:
    backgroundColor: "{colors.cover}"
    textColor: "{colors.cover-ink}"
    rounded: "{rounded.none}"
    padding: "1.25rem 4rem 1.25rem 2.5rem"
    height: "5.5rem"
  search-trigger:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink-faint}"
    rounded: "{rounded.sm}"
    height: "2.75rem"
    width: "17.5rem"
  contents-toggle:
    textColor: "{colors.cover-ink}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "0.625rem 0.875rem"
  contents-toggle-hover:
    backgroundColor: "{colors.cover-deep}"
  contents-link:
    textColor: "{colors.ink}"
    typography: "{typography.navigation}"
    rounded: "{rounded.sm}"
    padding: "0.15rem 0.5rem"
  contents-link-hover:
    backgroundColor: "{colors.leaf-strong}"
  contents-link-current:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
  copy-button:
    backgroundColor: "{colors.page}"
    textColor: "{colors.cover}"
    rounded: "{rounded.sm}"
    padding: "0.375rem 0.625rem"
  copy-button-hover:
    backgroundColor: "{colors.leaf}"
  listing:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    typography: "{typography.code}"
    rounded: "{rounded.none}"
    padding: "1rem 0 1.125rem"
  inline-code:
    backgroundColor: "{colors.leaf}"
    rounded: "{rounded.sm}"
    padding: "0.1em 0.3em"
  note:
    backgroundColor: "{colors.leaf}"
    rounded: "{rounded.none}"
    padding: "1rem 1.25rem"
  chapter-opener:
    backgroundColor: "{colors.cover}"
    textColor: "{colors.cover-ink}"
    padding: "0 4.5rem 2.5rem"
---

# Design System: promptfoo4j documentation

## Overview

**Creative North Star: "The Java Reference Book"**

The site looks and works like a technical book on a Java developer's desk. A solid teal cover band runs across the top, a pale teal contents leaf stays open on the left, and the text sits on a plain white page. Chapters and sections are numbered, and the same number follows the reader through the contents, the page title and the page turn.

The mood is calm and dense in the way of a reference book. Serif type carries the reading, a sans serif carries everything used to find your way, and code and tables are set between rules on the page itself instead of inside boxes. There is one light theme.

Motion is limited to state changes: the copy button and the search overlay fade in 150ms. Nothing animates on load or on scroll, and transitions stop when the reader asks for reduced motion.

**Key Characteristics:**
- Solid teal cover band, pale teal contents, white page
- Chapter and section numbers shared by every navigation element
- Oversized serif numeral on chapter openers
- Code and tables between a thick rule and a thin rule
- Orange only for the reader's place

## Colors

One strong teal on white, with pale tints of the same teal for apparatus and a rare orange marker. Both come from the logo: teal from the hat and orange from the fur. Its yellow and purple stay in the logo.

### Primary
- **Cover Teal** (`cover`): the header band, chapter openers, links, chapter and section numbers, table and listing rules, list markers, text selection and code keywords.
- **Deep Cover Teal** (`cover-deep`): hover and open state of the Contents button on the band.

### Secondary
- **Place Orange** (`place`): the keyboard focus outline on light surfaces. Its contrast on white is 5.2:1.
- **Place Orange Ink** (`place-ink`): the text version of the marker: the current number in the contents and the current section in the margin.

### Neutral
- **Page White** (`page`): the reading surface, the search field, and the current row in the contents.
- **Leaf Teal** (`leaf`): the contents, inline code and notes.
- **Strong Leaf Teal** (`leaf-strong`): hover on a contents row.
- **Rule Teal** (`rule`): thin dividers between rows and list items, and the copy button border.
- **Scroll Shade** (`scroll-shade`): the edge shade that shows a scrolling area has more content.
- **Book Ink** (`ink`): body text, headings and contents entries.
- **Soft Ink** (`ink-soft`): section numbers in the contents, margin links, "Previous" and "Next", and the colophon.
- **Faint Ink** (`ink-faint`): search placeholder and code comments.
- **Cover Ink** (`cover-ink`) and **Soft Cover Ink** (`cover-ink-soft`): text on teal, for titles and for supporting text and borders.

### Code
- Keys and keywords use Cover Teal, strings use **String Olive** (`string`), numbers and literals use **Number Brown** (`number`), and annotations use **Annotation Purple** (`meta`). Class and method names are bold in Book Ink. These hues appear only inside listings.

### Named Rules
**The Reader's Place Rule.** Orange answers only "where am I?": the current page, the current section and the keyboard focus. On teal the focus outline is white.

**The Cover Rule.** Solid teal fields belong to the header band and the chapter openers. Inside a page, teal appears as text and rules.

## Typography

**Display and Body Font:** Source Serif 4 (with Georgia, serif)
**Navigation and Label Font:** Source Sans 3 (with system-ui, sans-serif)
**Mono Font:** JetBrains Mono (with ui-monospace, Menlo, monospace)

**Character:** A sturdy text serif makes the page read as a book, and its companion sans keeps the apparatus small and clear. All three families are served by the site, from the Fontsource packages on mvnpm, in the regular, semibold and bold weights that the styles use.

### Hierarchy
- **Display** (700, 13rem, 0.8): the chapter numeral on openers, with lining figures. 6.5rem on narrow screens.
- **Headline** (700, 2.75rem, 1.15): one page title, at most 24 characters wide outside the home page. 2.125rem on narrow screens.
- **Title** (700, 1.75rem, 1.25): sections of a page. 1.5rem on narrow screens.
- **Small title** (700, 1.3125rem, 1.3): subsections.
- **Body** (400, 1.125rem, 1.6): reading text, in a column of at most 43rem. 1.0625rem on narrow screens.
- **Label** (600, 1rem, 1.4): file names above listings, table headers and note titles, in sans and sentence case.
- **Table** (400, 1rem, 1.45): table text, in sans.
- **Navigation** (400, 0.9375rem, 1.3): the contents, where chapter titles are 600 at 1.0625rem. The margin and the colophon use the same size with looser lines.
- **Code** (400, 0.875rem, 1.65): listings, without ligatures. Inline code is 0.84em of the text around it.

### Named Rules
**The Two Voices Rule.** Serif is for what you read; sans is for what you use to navigate, label, operate or look up in a table.

**The Section Number Rule.** Section numbers are in sans, weight 600 beside titles, with tabular figures. Only the opener numeral is serif.

## Layout

The wide layout is a book: a 20.625rem contents leaf at the left and the page at the right. The contents stick to the top of the viewport and scroll on their own, and the current entry is brought into view. The page has 4.5rem side gutters, 3.5rem above and 5rem below.

The cover band is 5.5rem tall on every page. Text and section lists stay within 43rem. The home page may reach 60rem to place two listings side by side, in a 2 to 3 ratio.

From 80rem, section pages gain a quiet margin of 11rem to 13rem with the headings of the page. It has no background or border, so the page still reads as one sheet.

At 62rem and below, the page becomes one column with 1.25rem gutters. The search field takes its own row in the band, and the contents move behind a Contents button; without JavaScript they stay open. Columns stack and the chapter numeral moves above the title. At 40rem and below, table rows stack into labelled blocks.

Vertical rhythm: 1.125rem after paragraphs, 1.5rem before a listing or table and 1.75rem after it, 3rem before a section title, and 4rem before the page turn.

## Elevation & Depth

The page is flat. Depth comes from fields of color: teal cover, pale leaf, white page. The current contents row turns white, as if the page showed through.

Two scrolling areas carry a 1.25rem shade in Scroll Shade: the lower edge of the contents and the right edge of a listing. The shade disappears at the end of the scroll. The search overlay is the only floating layer, over a translucent navy backdrop.

### Named Rules
**The Working Shade Rule.** A gradient appears only as a shade that shows more content is hidden, and it goes away when there is none.

## Shapes

Bands, leaves, notes and listings have square corners and meet edge to edge. Small things you can press, plus inline code and the current contents row, have a slight 3px corner.

Rules do the work of boxes. A 3px Cover Teal rule opens a listing or a table and a 1px rule closes it. Thin Rule Teal lines divide rows. Only the copy button and the Contents button have a full outline.

### Named Rules
**The Thick and Thin Rule.** Every listing and table opens with a 3px teal rule and closes with a 1px teal rule, with no side borders and no fill.

## Components

### Buttons
Small and plain; the text says what they do.
- **Contents button:** transparent on the band with a Soft Cover Ink outline and white label. Deep Cover Teal on hover and while open. It appears only at 62rem and below.
- **Copy button:** white with a Rule Teal outline and teal label, at the upper right of a listing. It appears when the listing is hovered or the button has keyboard focus, and is always visible on touch screens. Leaf Teal on hover. The label changes to "Copied" or "Copy failed" for two seconds.
- **Focus:** a 3px outline with a 2px offset, orange on light surfaces and white on the band.

### Links
Text links are Cover Teal with a 1px underline that becomes 2px on hover. Links in navigation and lists have no underline at rest; the page turn, margin and section lists gain one on hover, and the contents use a fill.

### Inputs / Fields
- **Name:** the logo at 2.5rem, then `promptfoo4j` in white on the band. It is smaller on phones and hidden at 23rem and below. The logo is also the icon of the browser tab.
- **Repository link:** the GitHub mark in white on the band, with a star and the count when it is known. Deep Cover Teal on hover. It sits before the search, so the count can appear without moving the other controls.
- **Search trigger:** a white field on the band, 17.5rem wide and 2.75rem tall, with a search icon and the keyboard shortcut in a Leaf Teal key. The border shows on hover. It takes the full width on narrow screens, without the shortcut.
- **Search overlay:** a white field and result list, at most 44rem wide, set 12vh from the top. Results use Leaf Teal on hover and underline the matched words in Cover Teal.

### Navigation
- **Contents:** two aligned columns, number and title. Chapters are teal and semibold; sections are Book Ink with a Soft Ink number. Hover fills the row with Strong Leaf Teal. The current row is white and semibold, with its number in Place Orange Ink.
- **Margin:** "On this page" and the headings of the page in Soft Ink. The section being read turns Place Orange Ink and semibold.
- **Page turn:** a thin teal rule, then the previous page at the left and the next at the right, each with its number and title in teal under a small Soft Ink word.

### Listings
Highlighted code between the thick and the thin rule, on the white page. The file path sits above in a semibold sans label when the listing is a file. Long lines scroll sideways inside the listing.

### Tables
Same rules as listings, set in sans. A thin teal rule closes the header and Rule Teal lines divide the rows. Cells align at the top left.

### Notes
A square Leaf Teal block with a teal semibold sans title. No icon and no border.

### Chapter opener (signature)
The cover band continues into the page and holds an oversized white numeral beside the chapter title and one supporting sentence. The numeral and the text share a last baseline. Below it, on white, comes the section list.

### Section list
A numbered list with a teal sans number, a teal serif title and one line of description, divided by thin rules. Chapter openers and the home page use it in place of cards.

## Do's and Don'ts

### Do:
- **Do** give every new page a chapter and section number, and let the contents, title and page turn show the same one.
- **Do** keep reading text within 43rem.
- **Do** open listings and tables with the 3px teal rule and close them with the 1px one.
- **Do** use Place Orange Ink, not Place Orange, when the marker is text.
- **Do** keep the contents open beside the page above 62rem.
- **Do** name the file above a listing when the reader must create or edit that file.

### Don't:
- **Don't** use orange for errors, warnings, links or emphasis.
- **Don't** put choices in cards; use the numbered section list or plain links with a sentence.
- **Don't** put listings in filled, dark or rounded boxes.
- **Don't** add shadows to elements that sit on the page.
- **Don't** use promptfoo's logo or make the site look like an official promptfoo site.
