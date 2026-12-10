> **Superseded (P0.1, 2026-12-10):** the agri-saas OpenAPI spec (`src/generated/openapi.json`) and its route code rule. This file describes the 2026-09-20 slice, whose code was deleted by P0.1 and is kept in git history at commit `cbf7a03`.

# What was verified, and where

Every claim in the README was read from `RodnaPamet/agri-saas` at commit
`main` on 2026-09-20, not inferred. Citations are file:line as of that date —
re-derive them if they have drifted; a rotted line number proves the citation
moved, not that the claim changed.

## 1. The redirect allowlist is the only platform-specific input

`src/lib/auth/native/auth-codes.ts` — `classifyRedirect` returns one of three
verdicts by **prefix match** over the allowlist. There is no scheme validation,
no `https` requirement, and no platform branch. An Android custom scheme is
admitted on exactly the same terms as the iOS one.

The list is read and split at `src/app/api/auth/native/complete/route.ts:44`:

```ts
env.NATIVE_AUTH_REDIRECT_ALLOWLIST.split(',')
```

and declared in `src/env.ts:220` as `z.string().default("")`.

**Why three verdicts and not a boolean:** an empty allowlist refuses every
redirect, which is indistinguishable from "this URI is not on the list" if you
only have `true`/`false`. On 2026-08-21 the variable was absent from production
entirely and the whole native flow was off, looking like a client bug. The
route logs `allowlist_unconfigured` separately for that reason — worth knowing
when Android sign-in first fails.

## 2. Bearer authentication is already wired across the API

`src/auth.ts` — `auth()` is a wrapper:

```ts
export async function auth(): Promise<Session | null> {
    const cookieSession = await getServerSession(authOptions);
    if (cookieSession?.user) return cookieSession;
    const { resolveBearerSession } = await import('@/lib/auth/native/bearer-principal');
    return resolveBearerSession();
}
```

The lazy `import()` exists so the Edge/middleware bundle never pulls it in.

Route coverage, counted 2026-09-20 over 353 `route.ts` files:

| path | routes | bearer |
|---|---|---|
| `getTenantCtx` → `getSessionOrThrow` → `auth()` | 213 | yes |
| `auth()` directly | 70 | yes |
| `getOrgCtx` → `getSessionOrThrow` | 11 | yes |
| raw `getServerSession` from `next-auth` | 5 | **no — fixed in #1032** |
| SCIM | 6 | separate scheme by design |

The five were `/account/profile`, `/account/language`, `/account/avatar`,
`/account/avatar/[userId]` and `/promotions/[id]/image` — all day-one account
features. They worked in a browser and 401'd a phone.
`tests/guards/native-bearer-auth-parity.test.ts` now blocks the pattern.

## 3. The origin bug that blocked iOS sign-in is fixed

`/api/auth/native/start` previously built its redirect from
`new URL(req.url).origin`, which behind the production reverse proxy is the
container's own address — it handed the browser `https://0.0.0.0:3000/...`,
unreachable from a phone. Now `route.ts:107`:

```ts
const baseUrl = env.APP_URL || url.origin;
```

The fallback keeps local dev working where `APP_URL` is unset. Android
inherits the fix; no action needed.

## 4. Tokens

`src/lib/auth/native/refresh-tokens.ts` exports `issueRefreshToken`,
`rotateRefreshToken`, `revokeFamily`, `revokeTokensForSession`. Rotation with
family revocation is the standard reuse-detection posture: a replayed refresh
token kills the whole family. An Android client must therefore persist the
**newest** refresh token after every refresh, or it will revoke its own session.

`NativeAuthCode` stores `codeHash` (SHA-256, `@unique`) and `codeChallenge`;
PKCE is **S256 only** — the schema comment states `plain` is refused because it
offers no proof of possession.

## 5. What is NOT proven

- **No end-to-end test drives a real Android client.** The parity test covers
  middleware; the integration tests cover the native token routes. Neither
  exercises a device.
- **The OpenAPI spec is not a complete contract.** The iOS repo explicitly
  retired an earlier claim that it was, and there is an
  `openapi-undocumented-baseline.json` ratchet tracking what is missing. Read
  the wire.
- **Route coverage was classified by grep** over which helper each file
  imports. It is a good proxy, not an audit; a route could authenticate through
  a path this missed.
