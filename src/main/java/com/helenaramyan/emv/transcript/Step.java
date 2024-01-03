package com.helenaramyan.emv.transcript;

import com.helenaramyan.emv.apdu.CommandApdu;
import com.helenaramyan.emv.apdu.ResponseApdu;

/** One command/response exchange between terminal and card. */
public record Step(String label, CommandApdu command, ResponseApdu response) {
}
