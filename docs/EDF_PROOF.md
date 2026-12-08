# Correctness Proof: Earliest Deadline First (EDF) via Exchange Argument

## Problem Statement (Stage 7 — Unit IV, Greedy)

Given $n$ notifications $J = \{1, 2, \dots, n\}$ processed sequentially on a single worker starting at time $t = 0$ with no idle gaps:
- Each notification $i$ has processing time $p_i \ge 0$ and deadline $d_i$.
- In a schedule $\sigma$, let $C_i(\sigma)$ denote the completion time of notification $i$, and define its lateness as:
  $$L_i(\sigma) = C_i(\sigma) - d_i$$
- **Objective:** Find a schedule minimizing the maximum lateness:
  $$L_{\max}(\sigma) = \max_{1 \le i \le n} L_i(\sigma)$$

## Greedy Rule (EDF)

Sort notifications in non-decreasing order of deadline:
$$d_{\sigma(1)} \le d_{\sigma(2)} \le \dots \le d_{\sigma(n)}$$

## Exchange-Argument Proof

1. **No idle time:** Any optimal schedule can have all idle gaps removed without increasing any completion time $C_i$, so we only consider gap-free permutations of $J$.
2. **Inversions:** An *inversion* in a schedule $\sigma$ is a pair $(i, j)$ such that $i$ is scheduled before $j$ while $d_i > d_j$. The EDF schedule is the unique schedule (up to equal-deadline ties) with **zero inversions**.
3. **Adjacent inversion existence:** If a schedule $\sigma$ has at least one inversion, then it must contain an *adjacent* inversion—some $i$ scheduled immediately before $j$ with $d_i > d_j$.
4. **Swapping an adjacent inversion:** Let $\sigma'$ be obtained from $\sigma$ by swapping adjacent jobs $i$ and $j$ (so $j$ precedes $i$ in $\sigma'$).
   - For every job $k \notin \{i, j\}$, the set of jobs preceding $k$ is unchanged, so $C_k(\sigma') = C_k(\sigma)$ and $L_k(\sigma') = L_k(\sigma)$.
   - In $\sigma$, $C_j(\sigma) = C_i(\sigma) + p_j$. After swapping:
     - $C_j(\sigma') = C_i(\sigma) - p_i + p_j < C_j(\sigma)$, so $L_j(\sigma') \le L_j(\sigma)$.
     - $C_i(\sigma') = C_j(\sigma)$, so:
       $$L_i(\sigma') = C_j(\sigma) - d_i < C_j(\sigma) - d_j = L_j(\sigma)$$
       because $d_i > d_j$.
   - Combining both inequalities:
     $$\max\big(L_i(\sigma'), L_j(\sigma')\big) \le L_j(\sigma) \le \max\big(L_i(\sigma), L_j(\sigma)\big)$$
   - Hence $L_{\max}(\sigma') \le L_{\max}(\sigma)$, while the number of inversions decreases by strictly $1$.
5. **Induction to optimality:** Starting from any optimal schedule $\sigma^*$ and repeatedly swapping adjacent inversions produces a finite sequence of schedules ending at the EDF schedule $\sigma_{\text{EDF}}$ with:
   $$L_{\max}(\sigma_{\text{EDF}}) \le L_{\max}(\sigma^*)$$
   Therefore, **EDF minimizes maximum lateness**.

## Complexity
- Sorting by deadline: $\Theta(n \log n)$ time.
- Single pass to compute completion times and $L_{\max}$: $\Theta(n)$ time.
- Total: **$O(n \log n)$ time**, **$O(n)$ space**.
