; Membership of one arbitrary package after RiskyApps.addNew. A null result leaves both sets untouched.
(set-logic QF_LIA)
(declare-const blocked Bool)
(declare-const offered Bool)
(declare-const risky Bool)
(define-fun fresh () Bool (and risky (not offered)))
(define-fun nextBlocked () Bool (or blocked fresh))
(define-fun nextOffered () Bool (or offered fresh))
(push)
; A previously offered app keeps the owner's decision. A second application adds nothing.
(assert (or (and offered (distinct blocked nextBlocked)) (and risky (not nextOffered))))
(check-sat)
(pop)
; Selector.matches passes either nth or (size + nth) to List.getOrNull.
(declare-const size Int)
(declare-const nth Int)
(assert (and (<= 0 size) (<= size 2147483647) (<= (- 2147483648) nth) (<= nth 2147483647)))
(define-fun index () Int (ite (< nth 0) (+ size nth) nth))
(assert (or (< index (- 2147483648)) (> index 2147483647)
            (distinct (and (<= 0 index) (< index size)) (and (<= (- size) nth) (< nth size)))))
(check-sat)

; isPresent skips this many matches from the front. A negative nth only asks for
; the existence of a suffix of length -nth, so its last index need not be found.
(reset)
(set-logic QF_LIA)
(declare-const hits Int)
(declare-const n Int)
(assert (and (<= 0 hits 2147483647) (<= (- 2147483648) n 2147483647)))
(define-fun skipped () Int (ite (< n 0) (- (+ n 1)) n))
(define-fun selected () Int (ite (< n 0) (+ hits n) n))
(assert (or (< skipped 0) (> skipped 2147483647)
            (distinct (< skipped hits) (and (<= 0 selected) (< selected hits)))))
(check-sat)
