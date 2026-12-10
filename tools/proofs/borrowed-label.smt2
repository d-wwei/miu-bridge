; Strings are sequences of UTF-16 code units, matching Kotlin String.length and take.
(define-sort Units () (Seq (_ BitVec 16)))
(declare-const prefix Units)
(declare-const suffix Units)
(define-fun cut ((s Units)) Units
  (ite (> (seq.len s) 80)
       (seq.++ (seq.extract s 0 79) (seq.unit #x2026))
       s))
; New unique labels extend a prefix and duplicate labels leave it alone.
; Once the prefix exceeds the limit, neither operation can affect the result.
(assert (> (seq.len prefix) 80))
(assert (distinct (cut prefix) (cut (seq.++ prefix suffix))))
(check-sat)
