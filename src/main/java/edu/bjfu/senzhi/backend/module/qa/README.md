# 知道智能问答与溯源转接模块（`module/qa/`）

- **归属模块**：M3（`feature-kg-qa`）
- **负责数据表（独享写入）**：`qa_chat_session`、`qa_chat_message`、`qa_answer_reference`
- **对应 Mapper XML 目录**：`src/main/resources/mapper/qa/`

## 核心职责

- 知道智能问答与多轮会话：支持自然语言提问、会话创建、历史会话查询及列表批量删除；超范围问题给出提示并引导至图鉴或专家。
- 回答模式封装与知识溯源：Java 服务端统一封装问答逻辑（关键词/模板匹配或外部 OpenAI 兼容接口），引用条目须关联真实存在的物种或知识实体；**模拟模式必须明确返回模拟标识，严禁伪造参考文献**。
- 专家转接：支持携带原问题及背景一键转交专家问答（调用 M6 `ExpertQuestionCreateService`），原智能回答保留可查。
- **协作约定**：禁止跨模块直接注入 Mapper。
