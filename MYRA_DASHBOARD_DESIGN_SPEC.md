# MYRA Dashboard — UI/UX Design Specification

Status: design review only  
Scope: Dashboard/Home concept 01  
Implementation status: intentionally untouched pending explicit `UI/UX APPROVED`

## 1. Product idea

MYRA is an AI assistant, not an analytics surface. The dashboard should feel like opening a calm, capable presence: the user immediately sees that MYRA is available and exactly how to start a conversation.

The composition is deliberately sparse but not empty:

1. MYRA identity and user greeting.
2. One dominant AI presence area that communicates state.
3. One combined text/voice interaction.
4. Three contextual shortcuts.
5. Three-item primary navigation.

No KPI strip, dense card grid, decorative statistics, or competing feature panels appear on Home.

## 2. Visual identity

- Brand character: calm, perceptive, precise, quietly futuristic.
- Product mark: a soft cyan/violet aperture/orb motif; no mascot or emoji dependency.
- Base theme: deep ink background with cool blue-black surfaces.
- Primary accent: luminous cyan for availability, focus, and primary action.
- Secondary accent: restrained violet for response/speaking state.
- Attention accent: warm coral only for an actionable error/attention state.
- Iconography: one outlined Lucide-style family, 1.75–2 px stroke, no Unicode symbols or mixed icon packs.

## 3. Design tokens

### Color

| Token | Value | Use |
|---|---|---|
| Background | `#090D16` | App canvas |
| Surface | `#111827` | Input and bounded controls |
| Elevated surface | `#151F31` | Menus, sheets, modal layers |
| Text primary | `#F5F7FB` | Headings and essential labels |
| Text secondary | `#98A3B7` | Supporting copy |
| Text tertiary | `#69758C` | Quiet navigation labels |
| Primary / active | `#79E1DF` | Availability, focus, CTA |
| Secondary / responding | `#A998FF` | Speaking/response identity |
| Success | `#7DE2B2` | Confirmed completion |
| Warning | `#F0B86E` | Caution or degraded capability |
| Error | `#FF8D9C` | Actionable failure |

The active, thinking, and speaking states share the same orb language but vary in hue, glow, copy, and restrained motion. Meaning never depends on color alone.

### Typography

Use a modern system sans or Inter-like family, with weights limited to 400 and 500 for a calm, editorial feel.

| Style | Size | Line height | Weight | Use |
|---|---:|---:|---:|---|
| Display | 40 px | 44 px | 500 | Design-level statement only |
| H1 | 28 px | 32 px | 500 | Main screen greeting |
| H2 | 20 px | 24 px | 500 | Section title |
| H3 | 16 px | 20 px | 500 | Component title |
| Body | 15 px | 22 px | 400 | Explanatory text |
| Caption | 12 px | 16 px | 400 | State hint, timestamps |
| Button | 13 px | 18 px | 500 | Actions |
| Label | 11 px | 14 px | 500 | Navigation and metadata |

Use sentence case. Avoid all-caps except the small brand eyebrow/label treatment.

### Geometry and spacing

- Spacing scale: 4 / 8 / 12 / 16 / 24 / 32 / 48 px.
- Screen side padding: 16 px compact, 20–24 px on larger phones.
- Section separation: 24 px; internal control gap: 8–12 px.
- App shell corner radius: 28–34 px only for the device-safe preview frame.
- Input radius: 18 px.
- Primary action button radius: 13–14 px.
- Quick action radius: 20 px.
- Avatar/profile: circular.
- Icon containers: circular for account/notification; compact rounded rectangle for the microphone action.
- Elevation: prefer contrast and blur-like tonal layering; use subtle shadows only for sheets/modal layers.

## 4. Dashboard layout

### Header

Left: MYRA mark + wordmark. Right: notification affordance only when there is something to act on; otherwise it can remain quiet. Greeting sits below the header and uses real user context (“Good evening, Arjun”) followed by one direct prompt (“What can I help you with?”).

The header does not contain multiple utilities, a large avatar, or a settings cluster.

### Primary interaction area

The center of the screen is owned by MYRA’s presence orb and state copy. The orb is not a decorative logo: it is the status surface for the assistant.

| State | Visual treatment | Copy | User action |
|---|---|---|---|
| Idle | Cyan/teal orb, soft halo, static | “MYRA is ready” | Tap mic or type |
| Listening | Slight scale-up, stronger cyan ring | “Listening…” | Speak or stop |
| Thinking | Very subtle breathing, shifted cool-violet tint | “Thinking…” | Wait; cancel only if needed |
| Speaking | Violet bias, no distracting loop | “Here’s what I found” | Read, interrupt, or continue |
| Completed | Returns to idle after response | “MYRA is ready” | Start next request |
| Attention | Coral bias, no alarming animation | “I need your attention” | Review connection/error |

The visual state must be paired with text and accessible semantics. The state change should be understandable with motion disabled.

### Interaction control

One combined interaction bar answers “How do I talk to MYRA?” immediately:

- Text field placeholder: “Ask MYRA anything…”
- Microphone is the only filled primary CTA.
- Tapping the mic enters Listening; tapping again stops/cancels listening.
- Keyboard opening keeps the field and send action above the IME; the orb can reduce in scale but must not disappear.
- Empty submit is disabled/no-op; disabled state uses reduced contrast, never a mysterious hidden action.

### Quick actions

Only three are present on Home:

- Ask MYRA — reinforces the primary action.
- Commands — exposes learnable structured actions without cluttering the center.
- Recent — gives continuity without turning Home into an activity feed.

Tools and Account live in navigation rather than becoming extra dashboard cards.

### Navigation

Bottom navigation has Home, Tools, Account. It is quiet and subordinate. Home is selected with cyan text/icon, not a large filled pill. Satellite can be introduced as a contextual destination within Tools or as a future top-level destination only if it becomes a primary repeated task.

## 5. Motion language

- Entrance: 220–280 ms ease-out, opacity + 8 px translation for the greeting and interaction bar.
- State transition: 280–360 ms ease-in-out; crossfade copy and gently interpolate orb scale/color.
- Listening feedback: one press response under 120 ms, then a stable stronger halo.
- Thinking: 1.8–2.2 s ease-in-out breathing loop, only while processing and disabled under reduced motion.
- Speaking: no infinite bounce; use a single response reveal and optional very low-amplitude pulse tied to actual audio only.
- Confirmation: 180–220 ms tint/label change; no toast unless the action is otherwise invisible.

Motion must never be the only carrier of state and must not delay action completion.

## 6. Responsive and device rules

- Design baseline: 360–390 dp portrait.
- Minimum supported width: 320 dp with 16 dp side padding.
- Large phones: increase breathing room, not component scale; preserve the orb’s visual dominance.
- Landscape: collapse the vertical presence area into a two-column layout only if the product supports landscape; keep interaction control within thumb reach.
- Respect status bar, display cutouts, navigation bars, and gesture insets.
- Keep interactive targets approximately 44 dp minimum.
- Maintain at least 16 sp for editable text to avoid unwanted keyboard zoom behavior.
- Test with font scaling, dark theme, reduced motion, TalkBack, and keyboard open.

## 7. Accessibility and feedback

- State is exposed as live, concise text: “MYRA is listening”, “MYRA is thinking”, “MYRA is speaking”.
- Microphone has an explicit label that changes to “Stop listening” while active.
- Error/attention state uses text plus icon/shape, not color alone.
- Focus rings remain visible against the dark surface.
- Contrast target: WCAG AA for body text and controls.
- Do not announce animation frames; announce state transitions only.

## 8. Review boundary

This package intentionally does not specify Compose structure, navigation refactors, libraries, backend changes, APK work, or device QA. Those belong after explicit client approval.

Approval gate: `UI/UX APPROVED`.

After approval, the next design pass should cover Tools, Satellite, Account, and Auth using the same tokens while allowing each screen to use its own appropriate layout.
