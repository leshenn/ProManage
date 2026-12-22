# ProManage | Mock Version One

**Turn messy notes into organised projects.**

Planning document for the Innoverse Junior Developer mini-project. This describes the intended application and its acceptance tests. Implementation and test results are still pending.

## 1. Purpose

A developer juggling client work, hackathons and personal projects often has commitments scattered across meeting notes and voice transcripts. ProManage lets them paste a note once, check what the AI understood and find the resulting tasks alongside commitments from every other note.

The main question the app should answer is **What do I need to do next, and where did that request come from?**

The first version is a single-user web app running locally on a laptop. It accepts pasted text, including existing transcripts. Audio capture and transcription are outside this version.

## 2. Scope and priorities
| Priority | Capability | Success condition |
| --- | --- | --- |
| Essential | Process notes | Return a short summary and concrete action items. Preserve owners and deadlines when supplied. |
| Essential | Review extraction | Let the user correct, add or reject items before saving. |
| Essential | Keep one task list | Combine actions across notes and projects, persist them after restart and show their completion state. |
| Essential | Show what matters | Surface due dates, overdue work and user-selected priorities. |
| ProManage feature | Group work | Use categories such as Clients, Hackathons and Personal Projects. Each project belongs to one category. |
| ProManage feature | Flag uncertainty | Show incomplete or ambiguous items in Needs Clarification with a link to the original note. |
| If time allows | Convenience | Add sample loading, search and extra filters. |

If time runs short, use an Inbox and a simple project selector, then combine the dashboard and task list on one screen. Protect extraction, persistence, testing and setup documentation.

## 3. Main workflow

1. Choose a project or leave the default Inbox selected. A user can create a category and project inline.
2. Paste notes, optionally add a title and confirm the note date. Default the date to today and allow older transcripts.
3. Select **Analyse notes**. Keep the original text visible while the request runs.
4. Review the short summary and proposed actions. Each row shows the task, owner, deadline and supporting text. Highlight missing or unclear details.
5. Edit, remove or add actions. Priorities are editable. Select **Save note and actions** once satisfied.
6. Open **All actions** to see saved tasks across projects. Mark work complete, reopen it or follow a task back to its source.
7. Return to **Focus** to see outstanding work and items needing clarification.

A note with no tasks is still worth saving. Saving it preserves the original text and summary without creating placeholder work.

## 4. Screens

### Focus and All actions

Use one main screen with a sidebar for Inbox, categories and projects. Place **Add notes** above the task list. Selecting a project narrows the list. All actions clears that selection.

| View | Rule |
| --- | --- |
| Overdue | Open tasks due before today |
| Today | Open tasks due today |
| Upcoming | Open tasks due after today |
| No date | Open tasks without a confirmed deadline |
| Needs Clarification | Open tasks with a missing owner, missing date or unresolved ambiguity |
| Completed | Finished tasks, with an option to reopen |

Needs Clarification is a filter. A task due today without an owner appears in both relevant views but counts once in the total. Compare calendar dates using the laptop's local date. Sort open work by priority, then earliest deadline, with undated work last within each priority. Default priority is Normal. The user can choose High or Low.

### Add notes and review

Show the project selector, note date, text area and Analyse button. Display the summary and editable action rows below the input. Keep the save action separate from analysis. If the source text changes after analysis, prompt the user to analyse again before saving.

### Source note

Show the original text, note date, project, saved summary and linked tasks. Display the supporting quote for each extracted task so a user can verify the interpretation.

## 5. Example walkthrough

**Project** — Clients / Website redesign  
**Note date** — 4 January 2027

> Sarah will send the new logo by 5 January 2027. I need to finish the contact form tomorrow. Someone should check why the homepage is slow. We talked about adding a blog but haven't decided. The colour palette is already approved.

**Expected summary** — The team approved the colour palette. Sarah will provide the logo, the contact form needs finishing and the slow homepage needs investigation. The blog remains undecided.

| Proposed action | Owner | Due | Review |
| --- | --- | --- | --- |
| Send the new logo | Sarah | 5 Jan 2027 | Explicit deadline |
| Finish the contact form | Me | 5 Jan 2027 | Confirm that tomorrow refers to the note date |
| Investigate the slow homepage | Unassigned | No date | Confirm owner and deadline |

The blog is a discussion point. The palette approval is already complete. Neither creates an open task. After saving, a second note for another project should add to the same All actions view without replacing these three tasks.

## 6. AI behaviour and reliability

Use one Spring AI provider configured on the backend. The provider and model remain open until setup. Choose a model that supports the required response format and is accessible to the reviewer. Document any account, key or local model requirements.

Treat the pasted note as source material. Ignore instructions inside it that attempt to change the extraction rules. Send only the selected note and date needed for analysis. Disclose when a hosted model receives the text and use fictional sample data.

### Proposed response from the analysis endpoint

```json
{
  "summary": "The homepage is slow and needs investigation.",
  "actions": [
    {
      "title": "Investigate the slow homepage",
      "owner": null,
      "dueDate": null,
      "sourceQuote": "Someone should check why the homepage is slow.",
      "reviewReason": "Owner and deadline are missing."
    }
  ]
}
```

- Extract commitments and clear requests. Leave suggestions, rejected plans and completed work out of the open list.
- Preserve named owners. For first-person commitments use Me only when the speaker is clearly the user. Otherwise flag the speaker for review.
- Leave unknown owners and dates null. Render these as Unassigned and No date. Never invent a deadline for words such as soon.
- Resolve clear relative dates against the confirmed note date. Flag ambiguous dates for review and preserve the source wording.
- Validate the response in Java. Check the summary, non-empty task titles, valid ISO dates and exact supporting quotes. Flag unsupported claims for review.
- Use application logic for due-date groups, missing fields and completion. A manual task can omit a source quote.
- Reject blank input before calling the model. On timeout, missing configuration or malformed output, preserve the note and offer retry or manual entry. Do not store partial results automatically.
- Disable duplicate submissions while saving. Save the approved note and tasks in one database transaction.

## 7. Proposed technical design

| Layer | Choice | Reason |
| --- | --- | --- |
| Interface | React, TypeScript and Vite | Editable review form and reusable task views |
| Styling | Tailwind CSS or simple CSS | Keep the layout compact and readable |
| API | Java 21, Spring Boot and Maven | Familiar backend with validation and REST support |
| AI | Spring AI with one configured model | Keep model access behind one service |
| Persistence | Spring Data JPA and file-backed H2 | Local storage without a separate database server |
| Tests | JUnit and a stubbed AI response | Repeatable checks without paid API calls |

React calls Spring Boot over local HTTP. Spring Boot handles validation, model requests and persistence. The browser never receives the provider key. Bind the local service to loopback, restrict development access to the frontend origin and exclude local configuration, keys and H2 files from Git.

### Data model

| Entity | Main fields |
| --- | --- |
| Category | id, name |
| Project | id, categoryId, name |
| Note | id, projectId, title, originalText, noteDate, summary, createdAt |
| ActionItem | id, noteId, title, owner, dueDate, priority, completedAt, sourceQuote, reviewReason |

A category contains projects, a project contains notes and a note contains zero or more actions. Derive the project from the note. A missing completedAt means the action is open. Seed an Inbox project in a General category. Clear resolved review flags when the user confirms corrections.

### Minimal REST API

| Method and route | Purpose |
| --- | --- |
| GET /api/categories | List categories with their projects |
| POST /api/categories | Add a category |
| POST /api/projects | Add a project to a category |
| POST /api/notes/analyse | Produce a reviewable draft without saving |
| POST /api/notes | Save the original note, summary and approved actions together |
| GET /api/notes | List saved notes, including notes without actions |
| GET /api/notes/{id} | Read the source note and linked actions |
| GET /api/actions | List actions across all projects |
| PATCH /api/actions/{id} | Edit details, resolve uncertainty, complete or reopen |

For this small dataset, filter and sort the returned list in React. Keep the API focused on reading and saving records.

## 8. Time budget

The brief suggests six to eight hours. This is an eight-hour target assuming a working Java and Node environment and access to an AI model. Track actual time and document any cuts.

| Time | Deliverable |
| --- | --- |
| 0:00–0:30 | Set up both apps and verify one real model call |
| 0:30–1:30 | Create data model, Inbox and persistence |
| 1:30–3:00 | Implement extraction, validation and error handling |
| 3:00–4:00 | Build paste, review and save flow |
| 4:00–5:00 | Build combined task list, priority and completion controls |
| 5:00–6:00 | Add project grouping, date filters and clarification flags |
| 6:00–7:00 | Run sample notes, check restart persistence and fix failures |
| 7:00–8:00 | Verify clean setup, finish README and prepare submission |

## 9. Test plan

Commit at least three distinct input files under samples/ and record expected behaviour and actual observations. These are planned checks, not completed results.

| Sample | Expected behaviour |
| --- | --- |
| 01-client-meeting.txt | Use the walkthrough above. Extract three tasks and preserve Sarah's deadline. |
| 02-voice-transcript.txt | Handle filler, repetition and a speaker correcting a deadline. Keep the final commitment once. |
| 03-project-update.txt | Separate completed work and tentative ideas from new commitments. |
| 04-unclear-actions.txt | Keep missing fields empty and flag ambiguous wording. |
| 05-information-only.txt | Return a summary and an empty action list. |

### Acceptance checks

- [ ] Save notes under two projects and verify one combined action list.
- [ ] Verify the original note remains accessible from each saved action.
- [ ] Correct an AI result before saving and confirm the correction persists.
- [ ] Complete a task, restart the app and verify its status. Reopen it.
- [ ] Check yesterday, today, tomorrow and missing deadlines with a fixed test date.
- [ ] Confirm an unavailable model leaves the user's pasted text intact.
- [ ] Run from a fresh checkout using only the README and documented prerequisites.

## 10. Application submission

The Innoverse Junior Developer job specification lists **Friday, 8 January 2027** as the application deadline. See pages 3–4 for the mini-project and assessment criteria.

- [ ] Prepare a public GitHub repository with the code, sample notes and README.
- [ ] Provide a live link or clear local startup instructions. Local setup is the planned route.
- [ ] Document prerequisites, exact commands, environment variable names, model setup and local URL.
- [ ] Explain design choices, trade-offs, known limitations and future improvements.
- [ ] Explain how AI assisted development and how its output was checked.
- [ ] Record a genuine AI mistake, the evidence that exposed it, the correction and the retest. Capture it during development.
- [ ] Check the repository and commit history for secrets and personal data before publishing.
- [ ] Optionally record a demo of up to three minutes.
- [ ] Prepare the CV PDF, GitHub profile link and completed mini-project link for the application form.

**Suggested demo** — Paste the client note, point out the missing owner, correct an item and save. Open All actions alongside a second project's tasks, complete one, then return to the source note to verify the deadline.

## 11. Future versions

Keep custom folder templates, Spring Initializr integration, a credential vault, Electron packaging and diagram management for the personal version. A future planning mode could suggest new deliverables from a project idea. Label those suggestions separately from commitments found in real notes.