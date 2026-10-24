# Reference keyboard deletion contract

The earlier independent MVP used whole-grapheme deletion. That is not the
contract of every ordinary-text path in the supplied client. The recovered
`LatinIME` delete branch calls `o0oo0oo0/o000O00O.BsUTWEAMAI(67, 0)`, which sends
Android `KEYCODE_DEL` down/up events through `o0oo0o0o/o00O.R7N8DF4OVS`.
These source methods are retained unchanged in the rebuilt client.

Android API 30's [BaseKeyListener implementation](https://android.googlesource.com/platform/prebuilts/fullsdk/sources/android-30/+/refs/heads/androidx-appcompat-release/android/text/method/BaseKeyListener.java)
handles an ordinary combining accent separately from its preceding base letter.
For decomposed `e` + U+0301, a backspace leaves `e`. Its emoji handling separately
recognizes surrogate, modifier and ZWJ sequences. This explains the observed
accent result; it is not evidence of a reconstruction failure.

The accent acceptance case now compares the actual keyboard touch result with
Android's own `TextKeyListener.backspace` on an independent editor containing the
same decomposed text. It does not replace the reference's deletion behavior with
the earlier MVP's policy. The other eight fixed expected-result checks remain
unchanged, including supplementary/ZWJ emoji, selected text and editor types.

The initial expectation of deleting both base and accent in one press was a
test-contract error. A passing corrected check still does not certify all
languages, composing sequences, physical devices or editor applications.
