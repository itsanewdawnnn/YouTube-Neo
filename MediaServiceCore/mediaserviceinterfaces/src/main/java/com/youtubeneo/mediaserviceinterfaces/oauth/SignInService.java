package com.youtubeneo.mediaserviceinterfaces.oauth;

import java.util.List;

import io.reactivex.rxjava3.core.Observable;

public interface SignInService {
    void signOut();
    boolean isSigned();
    List<Account> getAccounts();
    Account getSelectedAccount();
    void selectAccount(Account account);
    void removeAccount(Account account);
    void setOnChange(Runnable onChange);

    Observable<Void> signOutObserve();
    Observable<Boolean> isSignedObserve();
    Observable<List<Account>> getAccountsObserve();
}
