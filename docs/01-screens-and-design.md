# Screens and design system (Stages 1–2)

## Reference images
| Ref | File | Maps to | Keep | Drop or change |
|---|---|---|---|---|
| R1 | 1001172820 | Home feed | Top tabs, glass cards, 2–3 image grid, centre “+” | “Events” tab, “Check in” (becomes Search) |
| R2 | 1001172821 | Topic/community feed | Segmented tab bar, sort menu, video card, stat pills | Stories-like character row (becomes topic picker), levels, badges, Tavern tab |
| R3 | 1001172822 | Notifications | Large glowing title, three category circles, rows with red badges | Top-Up, Rewards, Events, HoYoLAB rows; “Messages” label |
| R4 | 1001172823 | Own profile | Header art, ringed avatar, stats row, tabs, chips, empty state | Creator LAB, Craftspeople Center, game stats card, account level |

**Branding:** the references use HoYoverse names, characters and logos. None will ship. Avatar frames, mascot, header art and icons must be original (or licensed by you). Working name: `APP_NAME`.

## Design tokens (visual estimates, to be sampled and tuned in Stage 5)
| Token | Value |
|---|---|
| background | gradient `#07062A` → `#1A0A5C` |
| surface (card) | `#1B1A55` at 80% |
| surfaceBorder | 1dp gradient `#3D7BFF` → `#9B4DFF`, 50% |
| primary (cyan, selected) | `#4DF0FF` |
| secondary (violet) | `#A259FF` |
| accentPink (liked) | `#FF5CD6` |
| badge | `#E8203A` |
| textPrimary / textMuted | `#FFFFFF` / `#A9A6D6` |
| radius | card 20dp, media 10dp, chip and pill full, nav 24dp |
| spacing | 4, 8, 12, 16, 24dp; screen edge 16dp |
| type (sp) | title 28 bold, tab 18, username 17 semibold, body 15, meta 12 |
| icons | 24dp outline with soft glow; filled when selected |
| avatar | feed 48dp, profile 96dp |

Dark theme only for version 1. Glow is drawn without real-time blur to protect low-end phones.

## Reusable components
`CosmicBackground`, `GlassCard`, `AppBottomBar`, `GlowTabRow`, `PostCard`, `AuthorHeader`, `MediaGrid` (1: 16:9, 2: two squares, 3+: three 3:4 tiles with “+N”), `VideoThumbnail`, `StatPill`, `Avatar`, `FilterChipRow`, `NotificationRow`, `UnreadBadge`, `PrimaryButton`, `LoadingSkeleton`, `EmptyState`, `ErrorState`, `OfflineBanner`.

## Navigation
Home · Explore · **Create** (raised centre button) · Notifications · Profile. The four references each show a different bar; this follows your written spec with R1/R4 styling.

## Screen inventory
| # | Screen | Content | Based on |
|---|---|---|---|
| 1 | Splash | Logo, session restore | new |
| 2 | Sign up / Log in | Email, password, username, terms acceptance | new |
| 3 | Verify email / Reset password | Deep-link handling | new |
| 4 | Home | Following and Discover tabs, search button, feed | R1 |
| 5 | Explore | Search (users, posts), topic picker, Hot/New sort, previews | R2 |
| 6 | Create post | Text, topic, media tray, reorder, progress, retry, draft | new |
| 7 | Post details | Media pager, actions, comments and replies | R1 card |
| 8 | Video player | Full-screen adaptive playback | new |
| 9 | Notifications | Categories: Comments & mentions, Likes, Follows; history list | R3 |
| 10 | Profile (own/other) | Header, stats, Edit or Follow, Posts / Media / Saved (own only) | R4 |
| 11 | Edit profile | Avatar, username, display name, bio | new |
| 12 | Followers / Following | Paginated user list | new |
| 13 | Settings | Account, password, notifications, blocked, privacy, guidelines, delete, logout | R3 rows |
| 14 | Report sheet | Reason, description | new |
| 15 | Moderation (admins) | Report queue, decision, audit log | new |

Every data screen has loading, empty, error and offline states.
