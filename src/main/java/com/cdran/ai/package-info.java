/**
 * <b>Integration with the external LLM provider.</b> The chatbot client sits behind the {@code LlmChatClient} interface so services do not depend on a specific provider (Strategy pattern). All HTTP calls use Spring {@code RestClient}.
 */
package com.cdran.ai;
